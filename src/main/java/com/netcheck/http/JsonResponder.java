package com.netcheck.http;

import com.fasterxml.jackson.jr.ob.JSON;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Writes a value as a JSON response body.
 */
public final class JsonResponder {

    private final JSON json = JSON.std;

    public void send(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = json.asBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
