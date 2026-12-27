package com.netcheck.info;

/**
 * What a geolocation service knows about an IP address. Any field may be null.
 */
public record GeoInfo(String isp, String city, String countryCode) {
}
