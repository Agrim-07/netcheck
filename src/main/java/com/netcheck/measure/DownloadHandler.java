package com.netcheck.measure;

import com.netcheck.http.QueryParameters;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.util.OptionalLong;

/**
 * Streams {@code ?bytes=N} bytes to the browser, which times how fast they arrive.
 */
public final class DownloadHandler implements HttpHandler {

    static final String BYTES_PARAMETER = "bytes";
    private static final int OK = 200;
    private static final int BAD_REQUEST = 400;
    private static final int NO_BODY = -1;

    private final Payload payload;
    private final long maxBytes;

    public DownloadHandler(Payload payload, long maxBytes) {
        this.payload = payload;
        this.maxBytes = maxBytes;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            OptionalLong size = requestedSize(QueryParameters.of(exchange.getRequestURI()));
            if (size.isEmpty()) {
                exchange.sendResponseHeaders(BAD_REQUEST, NO_BODY);
                return;
            }
            exchange.getResponseHeaders().set("Content-Type", "application/octet-stream");
            exchange.sendResponseHeaders(OK, size.getAsLong());
            try (OutputStream out = exchange.getResponseBody()) {
                payload.writeTo(out, size.getAsLong());
            }
        }
    }

    private OptionalLong requestedSize(QueryParameters query) {
        try {
            long bytes = Long.parseLong(query.get(BYTES_PARAMETER).orElse(""));
            return bytes > 0 && bytes <= maxBytes ? OptionalLong.of(bytes) : OptionalLong.empty();
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
    }
}
