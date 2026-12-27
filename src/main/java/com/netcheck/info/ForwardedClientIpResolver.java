package com.netcheck.info;

import com.sun.net.httpserver.Headers;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Uses the first address in X-Forwarded-For, which a reverse proxy (nginx, a load balancer) adds.
 * Only use this behind a proxy you run: anyone can send the header to a server that faces the internet.
 */
public final class ForwardedClientIpResolver implements ClientIpResolver {

    static final String HEADER = "X-Forwarded-For";
    private static final Pattern IPV4 = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}");
    private static final Pattern IPV6 = Pattern.compile("[0-9A-Fa-f:.]*:[0-9A-Fa-f:.]*");

    private final ClientIpResolver fallback = new DirectClientIpResolver();

    @Override
    public InetAddress resolve(Headers requestHeaders, InetSocketAddress remoteAddress) {
        return Optional.ofNullable(requestHeaders.getFirst(HEADER))
                .map(value -> value.split(",", 2)[0].trim())
                .flatMap(ForwardedClientIpResolver::parseLiteral)
                .orElseGet(() -> fallback.resolve(requestHeaders, remoteAddress));
    }

    /**
     * Accepts only IP literals, so a host name in the header can never trigger a DNS lookup.
     */
    private static Optional<InetAddress> parseLiteral(String value) {
        if (!IPV4.matcher(value).matches() && !IPV6.matcher(value).matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(InetAddress.getByName(value));
        } catch (UnknownHostException e) {
            return Optional.empty();
        }
    }
}
