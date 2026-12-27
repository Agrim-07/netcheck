package com.netcheck.info;

import java.net.InetAddress;
import java.util.Optional;

/**
 * Finds the provider and location of an IP address.
 */
@FunctionalInterface
public interface GeoLookup {

    /** A lookup that never finds anything, for when the feature is switched off. */
    GeoLookup NONE = address -> Optional.empty();

    Optional<GeoInfo> lookup(InetAddress address);
}
