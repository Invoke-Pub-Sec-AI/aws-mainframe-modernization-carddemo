package com.amazonaws.carddemo.cardrecord.io;

import com.amazonaws.carddemo.cardrecord.codec.FixedWidthCodec;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Objects;

/** Processes canonical fixed-width records in physical order using bounded memory. */
public final class FixedBlockProcessor<T> {
    private final FixedWidthCodec<T> codec;

    public FixedBlockProcessor(FixedWidthCodec<T> codec) {
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    public long process(InputStream input, Charset charset, RecordConsumer<T> consumer) throws IOException {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(charset, "charset");
        Objects.requireNonNull(consumer, "consumer");
        byte[] block = new byte[codec.recordLength()];
        long index = 0;
        while (true) {
            int count = readBlock(input, block);
            if (count == 0) {
                return index;
            }
            if (count != block.length) {
                throw new TruncatedRecordException(index, block.length, count);
            }
            T value;
            try {
                value = codec.parse(block, charset);
            } catch (IllegalArgumentException exception) {
                throw new RecordValidationException(index, exception);
            }
            consumer.accept(index, value);
            index++;
        }
    }

    private static int readBlock(InputStream input, byte[] block) throws IOException {
        int offset = 0;
        while (offset < block.length) {
            int read = input.read(block, offset, block.length - offset);
            if (read < 0) {
                break;
            }
            if (read == 0) {
                int single = input.read();
                if (single < 0) {
                    break;
                }
                block[offset++] = (byte) single;
            } else {
                offset += read;
            }
        }
        return offset;
    }

    @FunctionalInterface
    public interface RecordConsumer<T> {
        void accept(long recordIndex, T value) throws IOException;
    }

    public static final class TruncatedRecordException extends EOFException {
        private static final long serialVersionUID = 1L;
        private final long index;

        public TruncatedRecordException(long recordIndex, int expected, int actual) {
            super("truncated record at index " + recordIndex + " (expected " + expected
                    + " bytes, received " + actual + ")");
            this.index = recordIndex;
        }

        public long recordIndex() {
            return index;
        }
    }

    public static final class RecordValidationException extends IOException {
        private static final long serialVersionUID = 1L;
        private final long index;

        public RecordValidationException(long recordIndex, IllegalArgumentException cause) {
            super("invalid record at index " + recordIndex, cause);
            this.index = recordIndex;
        }

        public long recordIndex() {
            return index;
        }
    }
}
