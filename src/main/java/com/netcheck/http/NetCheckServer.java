package com.netcheck.http;

import com.netcheck.config.ServerConfig;
import com.netcheck.info.ClientIpResolver;
import com.netcheck.info.ConnectionInfoHandler;
import com.netcheck.info.GeoLookup;
import com.netcheck.limit.TransferLimiter;
import com.netcheck.measure.DownloadHandler;
import com.netcheck.measure.Payload;
import com.netcheck.measure.PingHandler;
import com.netcheck.measure.TransferGate;
import com.netcheck.measure.UploadHandler;
import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.SimpleFileServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Binds the API endpoints and the static web page to the JDK's built-in HTTP server.
 */
public final class NetCheckServer implements AutoCloseable {

    private static final int STOP_DELAY_SECONDS = 1;

    private static final Filter SECURITY_HEADERS = Filter.beforeHandler("Security headers", exchange -> {
        var headers = exchange.getResponseHeaders();
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; object-src 'none'; base-uri 'none'; frame-ancestors 'none'");
    });

    private static final Filter NO_STORE = Filter.beforeHandler("Disable caching",
            exchange -> exchange.getResponseHeaders().set("Cache-Control", "no-store"));

    private final HttpServer http;
    private final ExecutorService executor;

    private NetCheckServer(HttpServer http, ExecutorService executor) {
        this.http = http;
        this.executor = executor;
    }

    public static NetCheckServer start(ServerConfig config, ClientIpResolver ipResolver,
                                       GeoLookup geoLookup, Payload payload,
                                       TransferLimiter downloads, TransferLimiter uploads) throws IOException {
        HttpServer http = HttpServer.create(new InetSocketAddress(config.port()), 0);
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        http.setExecutor(executor);

        JsonResponder json = new JsonResponder();
        api(http, "/api/ping", new PingHandler(), "GET", "HEAD");
        api(http, "/api/download", new DownloadHandler(payload, config.maxDownloadBytes(),
                new TransferGate(ipResolver, downloads, json)), "GET");
        api(http, "/api/upload", new UploadHandler(config.maxUploadBytes(),
                new TransferGate(ipResolver, uploads, json), json), "POST");
        api(http, "/api/info", new ConnectionInfoHandler(ipResolver, geoLookup, config.serverName(), json), "GET");

        HttpContext web = http.createContext("/", SimpleFileServer.createFileHandler(config.webRoot()));
        web.getFilters().add(SECURITY_HEADERS);

        http.start();
        return new NetCheckServer(http, executor);
    }

    private static void api(HttpServer http, String path, HttpHandler handler, String... methods) {
        HttpContext context = http.createContext(path, handler);
        context.getFilters().add(new MethodFilter(Set.of(methods)));
        context.getFilters().add(NO_STORE);
        context.getFilters().add(SECURITY_HEADERS);
    }

    public int port() {
        return http.getAddress().getPort();
    }

    @Override
    public void close() {
        http.stop(STOP_DELAY_SECONDS);
        executor.close();
    }
}
