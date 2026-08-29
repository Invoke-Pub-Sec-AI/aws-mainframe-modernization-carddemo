package com.amazonaws.carddemo.records.reader;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.function.Consumer;

public final class FixedRecordReader {
    private FixedRecordReader() { }
    public static long read(InputStream input, int size, Consumer<byte[]> consumer) throws IOException {
        Objects.requireNonNull(input, "input"); Objects.requireNonNull(consumer, "consumer");
        if (size < 1) throw new IllegalArgumentException("record size must be positive");
        long count = 0;
        while (true) {
            byte[] record = input.readNBytes(size);
            if (record.length == 0) return count;
            if (record.length != size) throw new PartialRecordException((int) count, size, record.length);
            consumer.accept(record); count++;
        }
    }
}
