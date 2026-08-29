package com.amazonaws.carddemo.cardrecord.io;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

final class InputStreamFixtures {
    private InputStreamFixtures() { }

    static InputStream fragmented(byte[] bytes) {
        ByteArrayInputStream delegate = new ByteArrayInputStream(bytes);
        return new InputStream() {
            @Override public int read() { return delegate.read(); }
            @Override public int read(byte[] target, int offset, int length) {
                return delegate.read(target, offset, Math.min(1, length));
            }
        };
    }
}
