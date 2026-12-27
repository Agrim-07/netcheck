package com.netcheck.info;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the page shows about the visitor's connection.
 */
public record ConnectionInfo(String ip, String ipVersion, String isp, String location, String serverName) {

    public static ConnectionInfo of(InetAddress address, GeoInfo geo, String serverName) {
        return new ConnectionInfo(address.getHostAddress(), ipVersion(address), geo.isp(), location(geo), serverName);
    }

    public static ConnectionInfo withoutGeo(InetAddress address, String serverName) {
        return new ConnectionInfo(address.getHostAddress(), ipVersion(address), null, null, serverName);
    }

    private static String ipVersion(InetAddress address) {
        return address instanceof Inet6Address ? "IPv6" : "IPv4";
    }

    private static String location(GeoInfo geo) {
        String joined = Stream.of(geo.city(), geo.countryCode())
                .filter(part -> part != null && !part.isBlank())
                .collect(Collectors.joining(", "));
        return joined.isEmpty() ? null : joined;
    }

    /** Fields for the JSON response; unknown values are left out. */
    public Map<String, String> toJson() {
        Map<String, String> json = new LinkedHashMap<>();
        json.put("ip", ip);
        json.put("ipVersion", ipVersion);
        putIfKnown(json, "isp", isp);
        putIfKnown(json, "location", location);
        json.put("serverName", serverName);
        return json;
    }

    private static void putIfKnown(Map<String, String> json, String key, String value) {
        if (value != null) {
            json.put(key, value);
        }
    }
}
