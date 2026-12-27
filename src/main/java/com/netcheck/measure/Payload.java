package com.netcheck.measure;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Source of bytes for download tests.
 */
public interface Payload {

    /**
     * Writes exactly {@code bytes} bytes to {@code out}.
     */
    void writeTo(OutputStream out, long bytes) throws IOException;
}
