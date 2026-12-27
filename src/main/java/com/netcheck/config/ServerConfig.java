package com.netcheck.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/**
 * Settings for the server, read from environment variables so the same jar runs anywhere.
 *
 * @param port              TCP port to listen on (0 picks a free port)
 * @param webRoot           folder that holds index.html, css and js
 * @param trustProxy        read the client IP from X-Forwarded-For (only behind a proxy you control)
 * @param geoLookupEnabled  look up provider and city for the client IP
 * @param serverName        name shown as "Test server" in the page
 * @param maxDownloadBytes  largest download one request may ask for
 * @param maxUploadBytes    largest upload one request may send
 * @param clientBytesPerHour most data one client may download, and most it may upload, in an hour
 * @param serverBytesPerDay  most data the server sends for download tests in a day
 */
public record ServerConfig(
        int port,
        Path webRoot,
        boolean trustProxy,
        boolean geoLookupEnabled,
        String serverName,
        long maxDownloadBytes,
        long maxUploadBytes,
        long clientBytesPerHour,
        long serverBytesPerDay) {

    public static final String PORT = "NETCHECK_PORT";
    public static final String WEB_ROOT = "NETCHECK_WEB_DIR";
    public static final String TRUST_PROXY = "NETCHECK_TRUST_PROXY";
    public static final String GEO_LOOKUP = "NETCHECK_GEO_LOOKUP";
    public static final String SERVER_NAME = "NETCHECK_SERVER_NAME";
    public static final String MAX_DOWNLOAD = "NETCHECK_MAX_DOWNLOAD_BYTES";
    public static final String MAX_UPLOAD = "NETCHECK_MAX_UPLOAD_BYTES";
    public static final String CLIENT_PER_HOUR = "NETCHECK_CLIENT_BYTES_PER_HOUR";
    public static final String SERVER_PER_DAY = "NETCHECK_SERVER_BYTES_PER_DAY";

    private static final int DEFAULT_PORT = 8080;
    private static final long DEFAULT_MAX_TRANSFER = 64L * 1024 * 1024;
    private static final long DEFAULT_CLIENT_PER_HOUR = 1_000_000_000;
    private static final long DEFAULT_SERVER_PER_DAY = 2_000_000_000;
    private static final int MAX_PORT = 65_535;

    public ServerConfig {
        if (port < 0 || port > MAX_PORT) {
            throw new IllegalArgumentException("Port must be between 0 and " + MAX_PORT + ": " + port);
        }
        Objects.requireNonNull(webRoot, "webRoot");
        if (!Files.isDirectory(webRoot)) {
            throw new IllegalArgumentException("Web folder not found: " + webRoot);
        }
        webRoot = webRoot.toAbsolutePath().normalize();
        Objects.requireNonNull(serverName, "serverName");
        requirePositive(maxDownloadBytes, MAX_DOWNLOAD);
        requirePositive(maxUploadBytes, MAX_UPLOAD);
        requirePositive(clientBytesPerHour, CLIENT_PER_HOUR);
        requirePositive(serverBytesPerDay, SERVER_PER_DAY);
    }

    public static ServerConfig fromEnvironment(Map<String, String> env) {
        return new ServerConfig(
                Integer.parseInt(env.getOrDefault(PORT, String.valueOf(DEFAULT_PORT)).trim()),
                Path.of(env.getOrDefault(WEB_ROOT, "web")),
                Boolean.parseBoolean(env.getOrDefault(TRUST_PROXY, "false").trim()),
                Boolean.parseBoolean(env.getOrDefault(GEO_LOOKUP, "true").trim()),
                env.getOrDefault(SERVER_NAME, "This server"),
                bytes(env, MAX_DOWNLOAD, DEFAULT_MAX_TRANSFER),
                bytes(env, MAX_UPLOAD, DEFAULT_MAX_TRANSFER),
                bytes(env, CLIENT_PER_HOUR, DEFAULT_CLIENT_PER_HOUR),
                bytes(env, SERVER_PER_DAY, DEFAULT_SERVER_PER_DAY));
    }

    private static long bytes(Map<String, String> env, String name, long fallback) {
        return Long.parseLong(env.getOrDefault(name, String.valueOf(fallback)).trim());
    }

    private static void requirePositive(long value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be positive: " + value);
        }
    }
}
