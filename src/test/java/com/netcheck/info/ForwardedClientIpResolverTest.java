package com.netcheck.info;

import com.sun.net.httpserver.Headers;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ForwardedClientIpResolverTest {

    private static final InetSocketAddress PROXY = new InetSocketAddress("10.0.0.5", 51000);
    private final ForwardedClientIpResolver resolver = new ForwardedClientIpResolver();

    @Test
    void usesTheFirstForwardedAddress() {
        assertEquals("203.0.113.42", resolve("203.0.113.42, 10.0.0.1"));
    }

    @Test
    void acceptsIpv6() {
        assertEquals("2001:db8:0:0:0:0:0:1", resolve("2001:db8::1"));
    }

    @Test
    void fallsBackToTheConnectionWhenTheHeaderIsMissing() {
        assertEquals("10.0.0.5", resolver.resolve(new Headers(), PROXY).getHostAddress());
    }

    @Test
    void ignoresHostNamesSoNoDnsLookupHappens() {
        assertEquals("10.0.0.5", resolve("example.com"));
    }

    @Test
    void ignoresGarbage() {
        assertEquals("10.0.0.5", resolve("not an address"));
    }

    private String resolve(String forwardedFor) {
        Headers headers = new Headers();
        headers.add(ForwardedClientIpResolver.HEADER, forwardedFor);
        return resolver.resolve(headers, PROXY).getHostAddress();
    }
}
