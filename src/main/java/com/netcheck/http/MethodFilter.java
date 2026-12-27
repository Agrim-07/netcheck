package com.netcheck.http;

import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;

/**
 * Answers 405 Method Not Allowed for any HTTP method the endpoint does not support.
 */
final class MethodFilter extends Filter {

    private static final int METHOD_NOT_ALLOWED = 405;
    private static final int NO_BODY = -1;

    private final Set<String> allowed;
    private final String allowHeader;

    MethodFilter(Set<String> allowed) {
        this.allowed = Set.copyOf(allowed);
        this.allowHeader = String.join(", ", new TreeSet<>(allowed));
    }

    @Override
    public void doFilter(HttpExchange exchange, Chain chain) throws IOException {
        if (allowed.contains(exchange.getRequestMethod())) {
            chain.doFilter(exchange);
            return;
        }
        try (exchange) {
            exchange.getResponseHeaders().set("Allow", allowHeader);
            exchange.sendResponseHeaders(METHOD_NOT_ALLOWED, NO_BODY);
        }
    }

    @Override
    public String description() {
        return "Allows only " + allowHeader;
    }
}
