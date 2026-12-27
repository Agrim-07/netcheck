package com.netcheck.info;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IpApiGeoLookupTest {

    private HttpServer fakeService;
    private final AtomicReference<String> reply = new AtomicReference<>();
    private final AtomicReference<String> askedPath = new AtomicReference<>();

    @BeforeEach
    void startFakeService() throws IOException {
        fakeService = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        fakeService.createContext("/json/", exchange -> {
            askedPath.set(exchange.getRequestURI().toString());
            byte[] body = reply.get().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        fakeService.start();
    }

    @AfterEach
    void stopFakeService() {
        fakeService.stop(0);
    }

    @Test
    void readsProviderAndLocation() throws IOException {
        reply.set("{\"status\":\"success\",\"isp\":\"Example ISP\",\"city\":\"Dehradun\",\"countryCode\":\"IN\"}");

        Optional<GeoInfo> info = lookup().lookup(InetAddress.getByName("203.0.113.42"));

        assertEquals(Optional.of(new GeoInfo("Example ISP", "Dehradun", "IN")), info);
        assertTrue(askedPath.get().startsWith("/json/203.0.113.42?fields="));
    }

    @Test
    void isEmptyWhenTheServiceFails() throws IOException {
        reply.set("{\"status\":\"fail\",\"message\":\"reserved range\"}");

        assertTrue(lookup().lookup(InetAddress.getByName("203.0.113.42")).isEmpty());
    }

    @Test
    void isEmptyWhenTheServiceCannotBeReached() throws IOException {
        IpApiGeoLookup unreachable = new IpApiGeoLookup(HttpClient.newHttpClient(),
                URI.create("http://127.0.0.1:1/json/"), Duration.ofSeconds(2));

        assertTrue(unreachable.lookup(InetAddress.getByName("203.0.113.42")).isEmpty());
    }

    private IpApiGeoLookup lookup() {
        URI endpoint = URI.create("http://127.0.0.1:" + fakeService.getAddress().getPort() + "/json/");
        return new IpApiGeoLookup(HttpClient.newHttpClient(), endpoint, Duration.ofSeconds(2));
    }
}
