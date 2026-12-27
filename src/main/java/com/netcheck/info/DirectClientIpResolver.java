package com.netcheck.info;

import com.sun.net.httpserver.Headers;

import java.net.InetAddress;
import java.net.InetSocketAddress;

/**
 * Uses the address of the TCP connection. Correct when visitors connect to this server directly.
 */
public final class DirectClientIpResolver implements ClientIpResolver {

    @Override
    public InetAddress resolve(Headers requestHeaders, InetSocketAddress remoteAddress) {
        return remoteAddress.getAddress();
    }
}
