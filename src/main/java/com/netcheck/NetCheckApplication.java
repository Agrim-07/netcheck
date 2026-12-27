package com.netcheck;

import com.netcheck.config.ServerConfig;
import com.netcheck.http.NetCheckServer;
import com.netcheck.info.ClientIpResolver;
import com.netcheck.info.DirectClientIpResolver;
import com.netcheck.info.ForwardedClientIpResolver;
import com.netcheck.info.GeoLookup;
import com.netcheck.info.IpApiGeoLookup;
import com.netcheck.info.PublicAddressGeoLookup;
import com.netcheck.limit.BudgetTransferLimiter;
import com.netcheck.limit.TransferLimiter;
import com.netcheck.measure.Payload;
import com.netcheck.measure.RandomPayload;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Composition root: reads the configuration, wires the collaborators together and starts the server.
 */
public final class NetCheckApplication {

    private static final System.Logger LOG = System.getLogger(NetCheckApplication.class.getName());
    private static final int PAYLOAD_BLOCK_BYTES = 1 << 20;
    private static final Duration GEO_TIMEOUT = Duration.ofSeconds(3);

    private NetCheckApplication() {
    }

    public static void main(String[] args) throws IOException {
        ServerConfig config = ServerConfig.fromEnvironment(System.getenv());
        NetCheckServer server = NetCheckServer.start(
                config, clientIpResolver(config), geoLookup(config), payload(),
                downloadLimiter(config), uploadLimiter(config));
        Runtime.getRuntime().addShutdownHook(new Thread(server::close, "netcheck-shutdown"));
        LOG.log(Level.INFO, "NetCheck is running on http://localhost:{0} (serving {1})",
                String.valueOf(server.port()), config.webRoot());
    }

    private static ClientIpResolver clientIpResolver(ServerConfig config) {
        return config.trustProxy() ? new ForwardedClientIpResolver() : new DirectClientIpResolver();
    }

    private static GeoLookup geoLookup(ServerConfig config) {
        if (!config.geoLookupEnabled()) {
            return GeoLookup.NONE;
        }
        HttpClient client = HttpClient.newBuilder().connectTimeout(GEO_TIMEOUT).build();
        return new PublicAddressGeoLookup(new IpApiGeoLookup(client, IpApiGeoLookup.DEFAULT_ENDPOINT, GEO_TIMEOUT));
    }

    /** Hosting providers charge for data sent, so downloads also have a budget for the whole server. */
    private static TransferLimiter downloadLimiter(ServerConfig config) {
        return new BudgetTransferLimiter(
                config.clientBytesPerHour(), config.serverBytesPerDay(), Clock.systemUTC());
    }

    /** Data received is normally free, so uploads are only limited per client. */
    private static TransferLimiter uploadLimiter(ServerConfig config) {
        return new BudgetTransferLimiter(config.clientBytesPerHour(), Long.MAX_VALUE, Clock.systemUTC());
    }

    private static Payload payload() {
        return new RandomPayload(PAYLOAD_BLOCK_BYTES, ThreadLocalRandom.current());
    }
}
