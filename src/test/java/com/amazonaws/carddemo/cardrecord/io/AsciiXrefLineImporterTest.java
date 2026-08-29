package com.amazonaws.carddemo.cardrecord.io;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.amazonaws.carddemo.cardrecord.codec.FixedWidthCodec;
import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class AsciiXrefLineImporterTest {
    private static final Charset ASCII = StandardCharsets.US_ASCII;
    private static final String ROW = "123456789012345612345678912345678901";
    private final AsciiXrefLineImporter<byte[]> importer = new AsciiXrefLineImporter<>(new XrefBytesCodec());

    @Test
    void importsLfAndCrLfInOrderWithFourteenSpaces() throws Exception {
        List<byte[]> records = new ArrayList<>();
        String input = ROW + "\r\n" + ROW.replace('1', '2') + "\n";
        assertEquals(2, importer.process(new ByteArrayInputStream(input.getBytes(ASCII)), ASCII,
                (index, value) -> records.add(value)));
        assertArrayEquals(padded(ROW), records.get(0));
        assertArrayEquals(padded(ROW.replace('1', '2')), records.get(1));
    }

    @Test
    void acceptsFinalLineWithoutTerminator() throws Exception {
        assertEquals(1, importer.process(new ByteArrayInputStream(ROW.getBytes(ASCII)), ASCII,
                (index, value) -> { }));
    }

    @Test
    void rejectsWrongWidthsAndBareCarriageReturn() {
        for (String invalid : List.of(ROW.substring(1) + "\n", ROW + "x\n", ROW + "\r")) {
            assertThrows(AsciiXrefLineImporter.LineFormatException.class,
                    () -> importer.process(new ByteArrayInputStream(invalid.getBytes(ASCII)), ASCII,
                            (index, value) -> { }));
        }
    }

    @Test
    void rejectsNonAsciiCompatibleCharset() {
        assertThrows(IllegalArgumentException.class,
                () -> importer.process(new ByteArrayInputStream(ROW.getBytes(ASCII)),
                        StandardCharsets.UTF_16BE, (index, value) -> { }));
    }

    private static byte[] padded(String row) {
        byte[] result = Arrays.copyOf(row.getBytes(ASCII), 50);
        Arrays.fill(result, 36, 50, (byte) ' ');
        return result;
    }

    private static final class XrefBytesCodec implements FixedWidthCodec<byte[]> {
        @Override public int recordLength() { return 50; }
        @Override public byte[] parse(byte[] record, Charset charset) { return record.clone(); }
        @Override public byte[] serialize(byte[] value, Charset charset) { return value.clone(); }
    }
}
