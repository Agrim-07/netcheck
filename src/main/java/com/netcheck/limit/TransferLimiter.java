package com.netcheck.limit;

import java.net.InetAddress;

/**
 * Decides whether a client may move more test data. Callers reserve bytes before a transfer and
 * hand back what was not used, so a cancelled download only costs what was really sent.
 */
public interface TransferLimiter {

    /** Lets everything through. */
    TransferLimiter UNLIMITED = new TransferLimiter() {
        @Override
        public Decision reserve(InetAddress client, long bytes) {
            return Decision.ALLOWED;
        }

        @Override
        public void refund(InetAddress client, long bytes) {
            // Nothing is counted, so there is nothing to give back.
        }
    };

    Decision reserve(InetAddress client, long bytes);

    void refund(InetAddress client, long bytes);
}
