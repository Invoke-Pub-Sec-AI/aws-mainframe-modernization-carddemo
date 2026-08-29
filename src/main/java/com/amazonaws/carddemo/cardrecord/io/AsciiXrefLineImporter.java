package com.amazonaws.carddemo.cardrecord.io;

import com.amazonaws.carddemo.cardrecord.codec.FixedWidthCodec;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.Objects;

/** Imports the repository's 36-byte ASCII xref lines into canonical 50-byte values. */
public final class AsciiXrefLineImporter<T> {
    public static final int LINE_LENGTH = 36;
    public static final int FILLER_LENGTH = 14;
    private static final int END_OF_STREAM = -1;
    private static final int LINE_FEED = '\n';
    private static final int CARRIAGE_RETURN = '\r';
    private final FixedWidthCodec<T> codec;

    public AsciiXrefLineImporter(FixedWidthCodec<T> codec) {
        this.codec = Objects.requireNonNull(codec, "codec");
        if (codec.recordLength() != LINE_LENGTH + FILLER_LENGTH) {
            throw new IllegalArgumentException("xref codec must use 50-byte records");
        }
    }

    public long process(InputStream input, Charset charset,
                        FixedBlockProcessor.RecordConsumer<T> consumer) throws IOException {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(charset, "charset");
        Objects.requireNonNull(consumer, "consumer");
        requireAsciiCompatible(charset);
        byte[] line = new byte[LINE_LENGTH + 1];
        long index = 0;
        while (true) {
            int count = 0;
            int next = input.read();
            while (next != END_OF_STREAM && next != LINE_FEED && next != CARRIAGE_RETURN) {
                if (count < line.length) {
                    line[count] = (byte) next;
                }
                count++;
                next = input.read();
            }
            if (next == END_OF_STREAM && count == 0) {
                return index;
            }
            if (next == CARRIAGE_RETURN) {
                int lf = input.read();
                if (lf != LINE_FEED) {
                    throw new LineFormatException(index, "CR must be followed by LF");
                }
            }
            if (count != LINE_LENGTH) {
                throw new LineFormatException(index, "line must contain exactly 36 bytes");
            }
            byte[] canonical = Arrays.copyOf(line, codec.recordLength());
            Arrays.fill(canonical, LINE_LENGTH, canonical.length, (byte) ' ');
            try {
                consumer.accept(index, codec.parse(canonical, charset));
            } catch (IllegalArgumentException exception) {
                throw new FixedBlockProcessor.RecordValidationException(index, exception);
            }
            index++;
            if (next == END_OF_STREAM) {
                return index;
            }
        }
    }

    private static void requireAsciiCompatible(Charset charset) {
        byte[] expected = " 0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
                .getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        byte[] encoded = " 0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".getBytes(charset);
        if (!Arrays.equals(expected, encoded)) {
            throw new IllegalArgumentException("xref line import requires an ASCII-compatible charset");
        }
    }

    public static final class LineFormatException extends IOException {
        private static final long serialVersionUID = 1L;
        private final long index;

        public LineFormatException(long recordIndex, String reason) {
            super("invalid xref line at index " + recordIndex + ": " + reason);
            this.index = recordIndex;
        }

        public long recordIndex() {
            return index;
        }
    }
}
