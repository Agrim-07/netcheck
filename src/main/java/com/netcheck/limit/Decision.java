package com.netcheck.limit;

import java.time.Duration;

/**
 * The answer to a reservation.
 *
 * @param outcome    allowed, or which budget ran out
 * @param retryAfter how long until that budget is full again (zero when allowed)
 */
public record Decision(Outcome outcome, Duration retryAfter) {

    public enum Outcome { ALLOWED, CLIENT_LIMIT, SERVER_LIMIT }

    public static final Decision ALLOWED = new Decision(Outcome.ALLOWED, Duration.ZERO);

    public boolean allowed() {
        return outcome == Outcome.ALLOWED;
    }
}
