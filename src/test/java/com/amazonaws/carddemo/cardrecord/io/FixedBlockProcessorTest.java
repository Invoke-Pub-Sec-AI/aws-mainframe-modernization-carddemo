package com.amazonaws.carddemo.cardrecord.io;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.amazonaws.carddemo.cardrecord.codec.FixedWidthCodec;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FixedBlockProcessorTest {
    private static final Charset ASCII = StandardCharsets.US_ASCII;
    private final FixedBlockProcessor<byte[]> processor = new FixedBlockProcessor<>(new BytesCodec(3));

    @Test
    void preservesOrderAndReportsCount() throws Exception {
        List<byte[]> records = new ArrayList<>();
        long count = processor.process(new ByteArrayInputStream("abcdef".getBytes(ASCII)), ASCII,
                (index, value) -> records.add(value));
        assertEquals(2, count);
        assertArrayEquals("abc".getBytes(ASCII), records.get(0));
        assertArrayEquals("def".getBytes(ASCII), records.get(1));
    }

    @Test
    void acceptsEmptyInput() throws Exception {
        assertEquals(0, processor.process(InputStreamFixtures.fragmented(new byte[0]), ASCII,
                (index, value) -> { }));
    }

    @Test
    void fillsBlockAcrossShortReads() throws Exception {
        List<byte[]> records = new ArrayList<>();
        processor.process(InputStreamFixtures.fragmented("abcdef".getBytes(ASCII)), ASCII,
                (index, value) -> records.add(value));
        assertEquals(2, records.size());
    }

    @Test
    void rejectsTrailingPartialBlockWithItsZeroBasedIndex() {
        var error = assertThrows(FixedBlockProcessor.TruncatedRecordException.class,
                () -> processor.process(new ByteArrayInputStream("abcd".getBytes(ASCII)), ASCII,
                        (index, value) -> { }));
        assertEquals(1, error.recordIndex());
    }

    private record BytesCodec(int recordLength) implements FixedWidthCodec<byte[]> {
        @Override public byte[] parse(byte[] record, Charset charset) { return record.clone(); }
        @Override public byte[] serialize(byte[] value, Charset charset) { return value.clone(); }
    }
}
