package com.netcheck.measure;

import java.io.IOException;
import java.io.OutputStream;
import java.util.random.RandomGenerator;

/**
 * Repeats one block of random bytes. Random data cannot be shrunk by compression on the way,
 * so the measured speed is the real speed. The block is made once, so serving it costs no CPU.
 */
public final class RandomPayload implements Payload {

    private final byte[] block;

    public RandomPayload(int blockBytes, RandomGenerator random) {
        if (blockBytes <= 0) {
            throw new IllegalArgumentException("Block size must be positive: " + blockBytes);
        }
        this.block = new byte[blockBytes];
        random.nextBytes(block);
    }

    @Override
    public void writeTo(OutputStream out, long bytes) throws IOException {
        long remaining = bytes;
        while (remaining > 0) {
            int chunk = (int) Math.min(block.length, remaining);
            out.write(block, 0, chunk);
            remaining -= chunk;
        }
    }
}
