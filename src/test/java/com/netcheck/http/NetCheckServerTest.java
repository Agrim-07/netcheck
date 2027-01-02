package com.netcheck.http;

import com.netcheck.config.ServerConfig;
import com.netcheck.info.DirectClientIpResolver;
import com.netcheck.info.GeoInfo;
import com.netcheck.limit.BudgetTransferLimiter;
import com.netcheck.measure.RandomPayload;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Starts the real server on a free port and talks to it over HTTP. */
class NetCheckServerTest {

    private static final long LIMIT = 1_000_000;
    private static final long BUDGET = 1_500_000;
    private static final int REPLY_TIMEOUT_MS = 5_000;

    @TempDir
    Path web;

    private NetCheckServer server;
    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void start() throws IOException {
        Files.writeString(web.resolve("index.html"), "<!doctype html><title>t</title>");
        Files.createDirectories(web.resolve("js"));
        Files.writeString(web.resolve("js/main.js"), "export {};");
        ServerConfig config = new ServerConfig(0, web, false, true, "Test box", LIMIT, LIMIT, BUDGET, BUDGET);
        server = NetCheckServer.start(config, new DirectClientIpResolver(),
                ip -> Optional.of(new GeoInfo("Example ISP", "Dehradun", "IN")),
                new RandomPayload(1024, new SplittableRandom(7)),
                new BudgetTransferLimiter(BUDGET, BUDGET * 10, Clock.systemUTC()),
                new BudgetTransferLimiter(BUDGET, Long.MAX_VALUE, Clock.systemUTC()));
    }

    @AfterEach
    void stop() {
        server.close();
    }

    @Test
    void pingAnswersWithNoContentAndNoCaching() throws Exception {
        HttpResponse<Void> response = send(get("/api/ping"), HttpResponse.BodyHandlers.discarding());

        assertEquals(204, response.statusCode());
        assertEquals(Optional.of("no-store"), response.headers().firstValue("Cache-Control"));
    }

    @Test
    void downloadSendsExactlyTheRequestedBytes() throws Exception {
        HttpResponse<byte[]> response = send(get("/api/download?bytes=5000"), HttpResponse.BodyHandlers.ofByteArray());

        assertEquals(200, response.statusCode());
        assertEquals(5000, response.body().length);
    }

    @Test
    void downloadRefusesSizesOverTheLimitOrNotANumber() throws Exception {
        assertEquals(400, send(get("/api/download?bytes=" + (LIMIT + 1)), HttpResponse.BodyHandlers.discarding()).statusCode());
        assertEquals(400, send(get("/api/download?bytes=lots"), HttpResponse.BodyHandlers.discarding()).statusCode());
        assertEquals(400, send(get("/api/download"), HttpResponse.BodyHandlers.discarding()).statusCode());
    }

    @Test
    void downloadAnswers429OnceTheClientBudgetIsUsedUp() throws Exception {
        assertEquals(200, send(get("/api/download?bytes=" + LIMIT), HttpResponse.BodyHandlers.discarding()).statusCode());

        HttpResponse<String> refused = send(get("/api/download?bytes=" + LIMIT), HttpResponse.BodyHandlers.ofString());

        assertEquals(429, refused.statusCode());
        assertTrue(refused.headers().firstValue("Retry-After").isPresent());
        assertTrue(refused.body().contains("\"limit\":\"client\""), refused.body());
    }

    @Test
    void uploadCountsTheBytesReceived() throws Exception {
        HttpRequest request = request("/api/upload").POST(HttpRequest.BodyPublishers.ofByteArray(new byte[3000])).build();

        HttpResponse<String> response = send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("{\"receivedBytes\":3000}", response.body());
    }

    /** Sends the headers only. A client still busy sending a body can miss the reply when the server hangs up. */
    @Test
    void uploadRefusesBodiesOverTheLimitBeforeReadingThem() throws Exception {
        try (Socket socket = new Socket("127.0.0.1", server.port())) {
            socket.setSoTimeout(REPLY_TIMEOUT_MS);
            String headers = "POST /api/upload HTTP/1.1\r\nHost: localhost\r\nContent-Length: " + (LIMIT + 1) + "\r\n\r\n";
            socket.getOutputStream().write(headers.getBytes(StandardCharsets.US_ASCII));

            String statusLine = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII)).readLine();

            assertTrue(statusLine.startsWith("HTTP/1.1 413"), statusLine);
        }
    }

    @Test
    void infoDescribesTheConnection() throws Exception {
        HttpResponse<String> response = send(get("/api/info"), HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
        assertTrue(response.body().contains("\"serverName\":\"Test box\""), response.body());
        assertTrue(response.body().contains("\"ip\":"), response.body());
    }

    @Test
    void wrongMethodsGet405WithTheAllowedOnes() throws Exception {
        HttpResponse<Void> response = send(request("/api/info").POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.discarding());

        assertEquals(405, response.statusCode());
        assertEquals(Optional.of("GET"), response.headers().firstValue("Allow"));
    }

    @Test
    void servesThePageAndModulesWithTheRightTypes() throws Exception {
        HttpResponse<String> page = send(get("/"), HttpResponse.BodyHandlers.ofString());
        HttpResponse<String> script = send(get("/js/main.js"), HttpResponse.BodyHandlers.ofString());

        assertEquals(200, page.statusCode());
        assertTrue(page.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));
        assertTrue(script.headers().firstValue("Content-Type").orElse("").contains("javascript"),
                script.headers().firstValue("Content-Type").orElse("none"));
        assertEquals(Optional.of("nosniff"), page.headers().firstValue("X-Content-Type-Options"));
    }

    private HttpRequest get(String path) {
        return request(path).GET().build();
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port() + path));
    }

    private <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) throws Exception {
        return client.send(request, handler);
    }
}
