package com.netcheck.measure;

import com.netcheck.http.JsonResponder;
import com.netcheck.info.ClientIpResolver;
import com.netcheck.limit.Decision;
import com.netcheck.limit.Decision.Outcome;
import com.netcheck.limit.TransferLimiter;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.InetAddress;
import java.util.Map;

/**
 * Asks the limiter before a transfer starts and answers 429 Too Many Requests when it says no.
 */
public final class TransferGate {

    private static final int TOO_MANY_REQUESTS = 429;

    private final ClientIpResolver ipResolver;
    private final TransferLimiter limiter;
    private final JsonResponder json;

    public TransferGate(ClientIpResolver ipResolver, TransferLimiter limiter, JsonResponder json) {
        this.ipResolver = ipResolver;
        this.limiter = limiter;
        this.json = json;
    }

    /** Returns true when the transfer may go ahead. Otherwise the 429 reply has been sent. */
    boolean admit(HttpExchange exchange, long bytes) throws IOException {
        Decision decision = limiter.reserve(clientOf(exchange), bytes);
        if (decision.allowed()) {
            return true;
        }
        long retryAfterSeconds = Math.max(1, decision.retryAfter().toSeconds());
        exchange.getResponseHeaders().set("Retry-After", String.valueOf(retryAfterSeconds));
        json.send(exchange, TOO_MANY_REQUESTS, Map.of(
                "limit", decision.outcome() == Outcome.SERVER_LIMIT ? "server" : "client",
                "retryAfterSeconds", retryAfterSeconds));
        return false;
    }

    void refund(HttpExchange exchange, long bytes) {
        if (bytes > 0) {
            limiter.refund(clientOf(exchange), bytes);
        }
    }

    private InetAddress clientOf(HttpExchange exchange) {
        return ipResolver.resolve(exchange.getRequestHeaders(), exchange.getRemoteAddress());
    }
}
