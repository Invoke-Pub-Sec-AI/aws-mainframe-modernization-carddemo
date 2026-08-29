package com.amazonaws.carddemo.records;

import static org.junit.jupiter.api.Assertions.*;

import com.amazonaws.carddemo.records.cli.CardRecordsCli;
import com.amazonaws.carddemo.records.reader.FixedRecordReader;
import com.amazonaws.carddemo.records.reader.PartialRecordException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReaderCliTest {
    @TempDir Path temp;
    @Test void fixedReaderStreamsExactRecordsAndRejectsTrailingPartial() throws Exception {
        byte[] bytes = new byte[100]; var records = new java.util.ArrayList<byte[]>();
        assertEquals(2, FixedRecordReader.read(new ByteArrayInputStream(bytes), 50, records::add));
        assertEquals(2, records.size());
        assertThrows(PartialRecordException.class, () -> FixedRecordReader.read(new ByteArrayInputStream(new byte[51]), 50, ignored -> { }));
        records.clear();
        assertThrows(PartialRecordException.class, () -> FixedRecordReader.read(new ByteArrayInputStream(new byte[101]), 50, records::add));
        assertEquals(2, records.size(), "complete records preceding a partial tail are delivered");
    }
    @Test void cliEmitsCardOnceAndXrefTwice() throws Exception {
        byte[] sourceCards = Files.readAllBytes(Path.of("app/data/ASCII/carddata.txt"));
        Path card = temp.resolve("card.bin"); Files.write(card, Arrays.copyOf(sourceCards, 150));
        byte[] xrefBytes = String.format("%-50s", Files.readAllLines(Path.of("app/data/ASCII/cardxref.txt"), StandardCharsets.US_ASCII).getFirst()).getBytes(StandardCharsets.US_ASCII);
        Path xref = temp.resolve("xref.bin"); Files.write(xref, xrefBytes);
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        assertEquals(0, CardRecordsCli.run(new String[]{"card", card.toString(), "--profile", "ascii", "--validate"}, out, new PrintStream(err)));
        assertEquals(151, out.size()); assertEquals("records=1 outputImages=1" + System.lineSeparator(), err.toString()); out.reset(); err.reset();
        assertEquals(0, CardRecordsCli.run(new String[]{"xref", xref.toString(), "--profile", "ascii", "--validate"}, out, new PrintStream(err)));
        assertEquals(102, out.size()); assertArrayEquals(xrefBytes, Arrays.copyOfRange(out.toByteArray(), 0, 50));
        assertArrayEquals(xrefBytes, Arrays.copyOfRange(out.toByteArray(), 51, 101));
        assertEquals("records=1 outputImages=2" + System.lineSeparator(), err.toString());
    }
    @Test void cliMapsUsageValidationPartialAndIoWithoutRecordDisclosure() throws Exception {
        var out = new ByteArrayOutputStream(); var errBytes = new ByteArrayOutputStream(); var err = new PrintStream(errBytes);
        assertEquals(2, CardRecordsCli.run(new String[]{}, out, err)); assertTrue(errBytes.toString().contains("usage:"));
        errBytes.reset(); assertEquals(2, CardRecordsCli.run(new String[]{"bogus", temp.resolve("missing").toString(), "--profile", "ascii"}, out, err));
        errBytes.reset(); Path invalid = temp.resolve("invalid.bin"); byte[] bytes = new byte[150]; Arrays.fill(bytes, (byte) 'X'); Files.write(invalid, bytes);
        assertEquals(3, CardRecordsCli.run(new String[]{"card", invalid.toString(), "--profile", "ascii", "--validate"}, out, err));
        assertFalse(errBytes.toString().contains("XXXXXXXXXXXXXXXX"));
        errBytes.reset(); Files.write(invalid, new byte[1]);
        assertEquals(3, CardRecordsCli.run(new String[]{"card", invalid.toString(), "--profile", "ascii"}, out, err));
        errBytes.reset(); assertEquals(4, CardRecordsCli.run(new String[]{"card", temp.resolve("missing").toString(), "--profile", "ascii"}, out, err));
    }
    @Test void cliRejectsOpaqueBytesUnderAsciiProfileAndMapsOutputFailure() throws Exception {
        Path opaque = temp.resolve("opaque.bin");
        byte[] bytes = new byte[150]; Arrays.fill(bytes, (byte) 0xC1); Files.write(opaque, bytes);
        var errBytes = new ByteArrayOutputStream(); var err = new PrintStream(errBytes);
        assertEquals(3, CardRecordsCli.run(new String[]{"card", opaque.toString(), "--profile", "ascii"}, new ByteArrayOutputStream(), err));
        assertFalse(errBytes.toString().contains("\u00c1"));
        OutputStreamThatFails failing = new OutputStreamThatFails(); errBytes.reset();
        Path valid = temp.resolve("valid.bin"); Files.write(valid, Arrays.copyOf(Files.readAllBytes(Path.of("app/data/ASCII/carddata.txt")), 150));
        assertEquals(4, CardRecordsCli.run(new String[]{"card", valid.toString(), "--profile", "ascii"}, failing, err));
        assertEquals("I/O failure: unable to write output" + System.lineSeparator(), errBytes.toString());
    }

    private static final class OutputStreamThatFails extends java.io.OutputStream {
        @Override public void write(int value) throws java.io.IOException { throw new java.io.IOException("secret record material"); }
    }
}
