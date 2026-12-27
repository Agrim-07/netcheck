package com.netcheck.info;

import com.sun.net.httpserver.Headers;

import java.net.InetAddress;
import java.net.InetSocketAddress;

/**
 * Works out the public IP address of the visitor.
 */
public interface ClientIpResolver {

    InetAddress resolve(Headers requestHeaders, InetSocketAddress remoteAddress);
}
