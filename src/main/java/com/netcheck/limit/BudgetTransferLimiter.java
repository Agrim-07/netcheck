package com.netcheck.limit;

import com.netcheck.limit.Decision.Outcome;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

/**
 * Two byte budgets: one per client per hour, so nobody can hog the server, and one for the whole
 * server per day, so the hosting bill has a hard ceiling. Budgets refill at the start of each UTC
 * hour and day. Usage lives in memory, so a restart starts the budgets again.
 */
public final class BudgetTransferLimiter implements TransferLimiter {

    private static final long HOUR_SECONDS = Duration.ofHours(1).toSeconds();
    private static final long DAY_SECONDS = Duration.ofDays(1).toSeconds();
    private static final int MAX_TRACKED_CLIENTS = 50_000;
    private static final int IPV6_NETWORK_BYTES = 8;

    private final long clientBytesPerHour;
    private final long serverBytesPerDay;
    private final Clock clock;

    private final Map<String, Long> usedByClient = new HashMap<>();
    private long usedByServer;
    private long hour;
    private long day;

    public BudgetTransferLimiter(long clientBytesPerHour, long serverBytesPerDay, Clock clock) {
        if (clientBytesPerHour <= 0 || serverBytesPerDay <= 0) {
            throw new IllegalArgumentException("Budgets must be positive");
        }
        this.clientBytesPerHour = clientBytesPerHour;
        this.serverBytesPerDay = serverBytesPerDay;
        this.clock = clock;
    }

    @Override
    public synchronized Decision reserve(InetAddress client, long bytes) {
        long now = clock.instant().getEpochSecond();
        startNewWindows(now);
        if (bytes > serverBytesPerDay - usedByServer) {
            return refused(Outcome.SERVER_LIMIT, DAY_SECONDS, now);
        }
        String key = keyOf(client);
        long used = usedByClient.getOrDefault(key, 0L);
        boolean tableFull = usedByClient.size() >= MAX_TRACKED_CLIENTS && !usedByClient.containsKey(key);
        if (tableFull || bytes > clientBytesPerHour - used) {
            return refused(Outcome.CLIENT_LIMIT, HOUR_SECONDS, now);
        }
        usedByClient.put(key, used + bytes);
        usedByServer += bytes;
        return Decision.ALLOWED;
    }

    @Override
    public synchronized void refund(InetAddress client, long bytes) {
        startNewWindows(clock.instant().getEpochSecond());
        // A budget may have refilled since the reservation, so usage never goes below zero.
        usedByClient.computeIfPresent(keyOf(client), (key, used) -> Math.max(0, used - bytes));
        usedByServer = Math.max(0, usedByServer - bytes);
    }

    private void startNewWindows(long now) {
        if (now / HOUR_SECONDS != hour) {
            hour = now / HOUR_SECONDS;
            usedByClient.clear();
        }
        if (now / DAY_SECONDS != day) {
            day = now / DAY_SECONDS;
            usedByServer = 0;
        }
    }

    private static Decision refused(Outcome outcome, long windowSeconds, long now) {
        return new Decision(outcome, Duration.ofSeconds(windowSeconds - now % windowSeconds));
    }

    /** One home gets a whole IPv6 /64 network, so its addresses share a budget. */
    private static String keyOf(InetAddress client) {
        byte[] address = client.getAddress();
        return HexFormat.of().formatHex(
                client instanceof Inet6Address ? Arrays.copyOf(address, IPV6_NETWORK_BYTES) : address);
    }
}
