package com.netcheck.info;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Optional;

/**
 * Skips addresses that only exist inside a local network, which no geolocation service can place.
 */
public final class PublicAddressGeoLookup implements GeoLookup {

    private static final int UNIQUE_LOCAL_MASK = 0xfe;
    private static final int UNIQUE_LOCAL_PREFIX = 0xfc;

    private final GeoLookup delegate;

    public PublicAddressGeoLookup(GeoLookup delegate) {
        this.delegate = delegate;
    }

    @Override
    public Optional<GeoInfo> lookup(InetAddress address) {
        return isPublic(address) ? delegate.lookup(address) : Optional.empty();
    }

    static boolean isPublic(InetAddress address) {
        return !(address.isLoopbackAddress()
                || address.isSiteLocalAddress()
                || address.isLinkLocalAddress()
                || address.isAnyLocalAddress()
                || isUniqueLocalIpv6(address));
    }

    private static boolean isUniqueLocalIpv6(InetAddress address) {
        return address instanceof Inet6Address
                && (address.getAddress()[0] & UNIQUE_LOCAL_MASK) == UNIQUE_LOCAL_PREFIX;
    }
}
