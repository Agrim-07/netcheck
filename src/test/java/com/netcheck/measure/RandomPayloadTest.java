package com.netcheck.measure;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RandomPayloadTest {

    @Test
    void writesExactlyTheRequestedBytesAcrossSeveralBlocks() throws IOException {
        RandomPayload payload = new RandomPayload(16, new SplittableRandom(1));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        payload.writeTo(out, 50);

        assertEquals(50, out.size());
    }

    @Test
    void writesNothingForZeroBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        new RandomPayload(16, new SplittableRandom(1)).writeTo(out, 0);

        assertEquals(0, out.size());
    }

    @Test
    void rejectsAnEmptyBlock() {
        assertThrows(IllegalArgumentException.class, () -> new RandomPayload(0, new SplittableRandom(1)));
    }
}
