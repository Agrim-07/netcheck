package com.netcheck.limit;

import com.netcheck.limit.Decision.Outcome;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BudgetTransferLimiterTest {

    private final MovableClock clock = new MovableClock(Instant.parse("2026-12-27T10:15:00Z"));
    private final BudgetTransferLimiter limiter = new BudgetTransferLimiter(100, 250, clock);

    @Test
    void refusesAClientThatUsedItsHourUntilTheNextHour() throws Exception {
        assertTrue(limiter.reserve(ip("203.0.113.1"), 100).allowed());

        Decision refused = limiter.reserve(ip("203.0.113.1"), 1);
        assertEquals(Outcome.CLIENT_LIMIT, refused.outcome());
        assertEquals(Duration.ofMinutes(45), refused.retryAfter());

        clock.advance(Duration.ofMinutes(45));
        assertTrue(limiter.reserve(ip("203.0.113.1"), 100).allowed());
    }

    @Test
    void refusesEveryoneOnceTheServerUsedItsDay() throws Exception {
        limiter.reserve(ip("203.0.113.1"), 100);
        limiter.reserve(ip("203.0.113.2"), 100);

        assertEquals(Outcome.SERVER_LIMIT, limiter.reserve(ip("203.0.113.3"), 60).outcome());
        assertTrue(limiter.reserve(ip("203.0.113.3"), 50).allowed());

        clock.advance(Duration.ofDays(1));
        assertTrue(limiter.reserve(ip("203.0.113.3"), 60).allowed());
    }

    @Test
    void givesBackBytesThatWereNotSent() throws Exception {
        limiter.reserve(ip("203.0.113.1"), 100);
        limiter.refund(ip("203.0.113.1"), 40);

        assertEquals(Outcome.CLIENT_LIMIT, limiter.reserve(ip("203.0.113.1"), 41).outcome());
        assertTrue(limiter.reserve(ip("203.0.113.1"), 40).allowed());
    }

    @Test
    void aRefundAfterARefillNeverAddsExtraBudget() throws Exception {
        limiter.reserve(ip("203.0.113.1"), 100);
        clock.advance(Duration.ofDays(1));
        limiter.refund(ip("203.0.113.1"), 100);

        assertEquals(Outcome.CLIENT_LIMIT, limiter.reserve(ip("203.0.113.1"), 101).outcome());
    }

    @Test
    void addressesInOneIpv6NetworkShareABudget() throws Exception {
        limiter.reserve(ip("2001:db8:1:2::a"), 100);

        assertEquals(Outcome.CLIENT_LIMIT, limiter.reserve(ip("2001:db8:1:2::b"), 1).outcome());
        assertTrue(limiter.reserve(ip("2001:db8:1:3::a"), 1).allowed());
    }

    @Test
    void rejectsBudgetsThatAreNotPositive() {
        assertThrows(IllegalArgumentException.class, () -> new BudgetTransferLimiter(0, 1, clock));
        assertThrows(IllegalArgumentException.class, () -> new BudgetTransferLimiter(1, 0, clock));
    }

    private static InetAddress ip(String literal) throws UnknownHostException {
        return InetAddress.getByName(literal);
    }

    private static final class MovableClock extends Clock {

        private Instant now;

        MovableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration by) {
            now = now.plus(by);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
