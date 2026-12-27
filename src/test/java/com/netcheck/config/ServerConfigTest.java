package com.netcheck.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerConfigTest {

    @TempDir
    Path web;

    @Test
    void usesDefaultsWhenOnlyTheWebFolderIsGiven() {
        ServerConfig config = ServerConfig.fromEnvironment(Map.of(ServerConfig.WEB_ROOT, web.toString()));

        assertEquals(8080, config.port());
        assertFalse(config.trustProxy());
        assertTrue(config.geoLookupEnabled());
        assertEquals("This server", config.serverName());
        assertEquals(web.toAbsolutePath().normalize(), config.webRoot());
    }

    @Test
    void readsEveryVariable() {
        ServerConfig config = ServerConfig.fromEnvironment(Map.of(
                ServerConfig.PORT, "9000",
                ServerConfig.WEB_ROOT, web.toString(),
                ServerConfig.TRUST_PROXY, "true",
                ServerConfig.GEO_LOOKUP, "false",
                ServerConfig.SERVER_NAME, "Mumbai",
                ServerConfig.MAX_DOWNLOAD, "1000",
                ServerConfig.MAX_UPLOAD, "2000",
                ServerConfig.CLIENT_PER_HOUR, "3000",
                ServerConfig.SERVER_PER_DAY, "4000"));

        assertEquals(9000, config.port());
        assertTrue(config.trustProxy());
        assertFalse(config.geoLookupEnabled());
        assertEquals("Mumbai", config.serverName());
        assertEquals(1000, config.maxDownloadBytes());
        assertEquals(2000, config.maxUploadBytes());
        assertEquals(3000, config.clientBytesPerHour());
        assertEquals(4000, config.serverBytesPerDay());
    }

    @Test
    void rejectsAPortOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> ServerConfig.fromEnvironment(
                Map.of(ServerConfig.WEB_ROOT, web.toString(), ServerConfig.PORT, "70000")));
    }

    @Test
    void rejectsAMissingWebFolder() {
        assertThrows(IllegalArgumentException.class, () -> ServerConfig.fromEnvironment(
                Map.of(ServerConfig.WEB_ROOT, web.resolve("missing").toString())));
    }

    @Test
    void rejectsZeroTransferLimits() {
        assertThrows(IllegalArgumentException.class, () -> ServerConfig.fromEnvironment(
                Map.of(ServerConfig.WEB_ROOT, web.toString(), ServerConfig.MAX_UPLOAD, "0")));
    }
}
