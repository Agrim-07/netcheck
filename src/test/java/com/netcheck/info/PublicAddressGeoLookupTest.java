package com.netcheck.info;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicAddressGeoLookupTest {

    private static final GeoInfo FOUND = new GeoInfo("Example ISP", "Dehradun", "IN");

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "192.168.1.10", "10.1.2.3", "172.16.0.9", "169.254.1.1", "::1", "fd00::1", "fe80::1"})
    void skipsLocalAddresses(String address) throws UnknownHostException {
        AtomicInteger calls = new AtomicInteger();
        GeoLookup lookup = new PublicAddressGeoLookup(ip -> {
            calls.incrementAndGet();
            return Optional.of(FOUND);
        });

        assertTrue(lookup.lookup(InetAddress.getByName(address)).isEmpty());
        assertEquals(0, calls.get());
    }

    @Test
    void asksTheDelegateForPublicAddresses() throws UnknownHostException {
        GeoLookup lookup = new PublicAddressGeoLookup(ip -> Optional.of(FOUND));

        assertEquals(Optional.of(FOUND), lookup.lookup(InetAddress.getByName("203.0.113.42")));
    }
}
