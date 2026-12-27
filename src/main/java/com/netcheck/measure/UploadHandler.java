package com.netcheck.measure;

import com.netcheck.http.JsonResponder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import java.util.OptionalLong;

/**
 * Reads and throws away what the browser uploads, then reports how many bytes arrived.
 * Requests must state their size up front so oversized uploads are refused before any reading.
 */
public final class UploadHandler implements HttpHandler {

    private static final int BAD_REQUEST = 400;
    private static final int LENGTH_REQUIRED = 411;
    private static final int PAYLOAD_TOO_LARGE = 413;
    private static final int OK = 200;
    private static final int NO_BODY = -1;

    private final long maxBytes;
    private final TransferGate gate;
    private final JsonResponder json;

    public UploadHandler(long maxBytes, TransferGate gate, JsonResponder json) {
        this.maxBytes = maxBytes;
        this.gate = gate;
        this.json = json;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String header = exchange.getRequestHeaders().getFirst("Content-Length");
            if (header == null) {
                exchange.sendResponseHeaders(LENGTH_REQUIRED, NO_BODY);
                return;
            }
            OptionalLong length = parseLength(header);
            if (length.isEmpty()) {
                exchange.sendResponseHeaders(BAD_REQUEST, NO_BODY);
                return;
            }
            if (length.getAsLong() > maxBytes) {
                exchange.sendResponseHeaders(PAYLOAD_TOO_LARGE, NO_BODY);
                return;
            }
            if (gate.admit(exchange, length.getAsLong())) {
                receive(exchange);
            }
        }
    }

    private void receive(HttpExchange exchange) throws IOException {
        long received;
        try (InputStream in = exchange.getRequestBody()) {
            received = in.transferTo(OutputStream.nullOutputStream());
        }
        json.send(exchange, OK, Map.of("receivedBytes", received));
    }

    private static OptionalLong parseLength(String header) {
        try {
            long length = Long.parseLong(header.trim());
            return length >= 0 ? OptionalLong.of(length) : OptionalLong.empty();
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
    }
}
