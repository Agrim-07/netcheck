package com.netcheck.measure;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;

/**
 * Answers as fast as possible with an empty response, so the browser can time a round trip.
 */
public final class PingHandler implements HttpHandler {

    private static final int NO_CONTENT = 204;
    private static final int NO_BODY = -1;

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.sendResponseHeaders(NO_CONTENT, NO_BODY);
        }
    }
}
