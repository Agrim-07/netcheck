package com.netcheck.measure;

import com.netcheck.http.QueryParameters;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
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
    private final TransferGate gate;

    public DownloadHandler(Payload payload, long maxBytes, TransferGate gate) {
        this.payload = payload;
        this.maxBytes = maxBytes;
        this.gate = gate;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            OptionalLong size = requestedSize(QueryParameters.of(exchange.getRequestURI()));
            if (size.isEmpty()) {
                exchange.sendResponseHeaders(BAD_REQUEST, NO_BODY);
                return;
            }
            if (gate.admit(exchange, size.getAsLong())) {
                stream(exchange, size.getAsLong());
            }
        }
    }

    private void stream(HttpExchange exchange, long bytes) throws IOException {
        CountingOutputStream out = new CountingOutputStream(exchange.getResponseBody());
        try {
            exchange.getResponseHeaders().set("Content-Type", "application/octet-stream");
            exchange.sendResponseHeaders(OK, bytes);
            payload.writeTo(out, bytes);
            out.close();
        } finally {
            gate.refund(exchange, bytes - out.count());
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
