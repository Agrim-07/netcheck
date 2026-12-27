package com.netcheck.info;

import com.fasterxml.jackson.jr.ob.JSON;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Looks addresses up with the ip-api.com JSON service (free for non-commercial use, 45 requests a minute).
 * Any failure gives an empty result, so the page still works without it.
 */
public final class IpApiGeoLookup implements GeoLookup {

    public static final URI DEFAULT_ENDPOINT = URI.create("http://ip-api.com/json/");
    private static final String FIELDS = "?fields=status,isp,city,countryCode";
    private static final String SUCCESS = "success";
    private static final int OK = 200;
    private static final System.Logger LOG = System.getLogger(IpApiGeoLookup.class.getName());

    private final HttpClient client;
    private final URI endpoint;
    private final Duration timeout;

    public IpApiGeoLookup(HttpClient client, URI endpoint, Duration timeout) {
        this.client = client;
        this.endpoint = endpoint;
        this.timeout = timeout;
    }

    @Override
    public Optional<GeoInfo> lookup(InetAddress address) {
        HttpRequest request = HttpRequest.newBuilder(endpoint.resolve(address.getHostAddress() + FIELDS))
                .timeout(timeout)
                .GET()
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == OK ? parse(response.body()) : Optional.empty();
        } catch (IOException e) {
            LOG.log(Level.DEBUG, "Geo lookup failed", e);
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private static Optional<GeoInfo> parse(String body) throws IOException {
        Map<String, Object> json = JSON.std.mapFrom(body);
        if (!SUCCESS.equals(json.get("status"))) {
            return Optional.empty();
        }
        return Optional.of(new GeoInfo(text(json, "isp"), text(json, "city"), text(json, "countryCode")));
    }

    private static String text(Map<String, Object> json, String key) {
        Object value = json.get(key);
        return value instanceof String s && !s.isBlank() ? s : null;
    }
}
