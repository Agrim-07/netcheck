package com.netcheck.info;

import com.netcheck.http.JsonResponder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.net.InetAddress;

/**
 * Tells the page the visitor's IP address, provider and location.
 */
public final class ConnectionInfoHandler implements HttpHandler {

    private static final int OK = 200;

    private final ClientIpResolver ipResolver;
    private final GeoLookup geoLookup;
    private final String serverName;
    private final JsonResponder json;

    public ConnectionInfoHandler(ClientIpResolver ipResolver, GeoLookup geoLookup,
                                 String serverName, JsonResponder json) {
        this.ipResolver = ipResolver;
        this.geoLookup = geoLookup;
        this.serverName = serverName;
        this.json = json;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            InetAddress address = ipResolver.resolve(exchange.getRequestHeaders(), exchange.getRemoteAddress());
            ConnectionInfo info = geoLookup.lookup(address)
                    .map(geo -> ConnectionInfo.of(address, geo, serverName))
                    .orElseGet(() -> ConnectionInfo.withoutGeo(address, serverName));
            json.send(exchange, OK, info.toJson());
        }
    }
}
