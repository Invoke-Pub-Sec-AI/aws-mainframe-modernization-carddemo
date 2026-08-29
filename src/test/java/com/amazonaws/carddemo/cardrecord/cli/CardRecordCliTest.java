package com.amazonaws.carddemo.cardrecord.cli;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CardRecordCliTest {
    @TempDir Path temporaryDirectory;

    @Test
    void validatesCanonicalCardAndRoundTripsWithoutMutation() throws Exception {
        byte[] record = cardRecord();
        Path input = temporaryDirectory.resolve("cards.dat");
        Path output = temporaryDirectory.resolve("cards.out");
        Files.write(input, record);
        assertEquals(CardRecordCli.SUCCESS, run("validate", "--type", "card", "--charset", "US-ASCII",
                "--input", input.toString()));
        assertEquals(CardRecordCli.SUCCESS, run("round-trip", "--type", "card", "--charset", "US-ASCII",
                "--input", input.toString(), "--output", output.toString()));
        assertArrayEquals(record, Files.readAllBytes(output));
    }

    @Test
    void importsAsciiXrefLinesToCanonicalRecords() throws Exception {
        Path input = temporaryDirectory.resolve("xref.txt");
        Path output = temporaryDirectory.resolve("xref.dat");
        Files.writeString(input, "123456789012345612345678912345678901\r\n", StandardCharsets.US_ASCII);
        assertEquals(CardRecordCli.SUCCESS, run("round-trip", "--type", "xref-ascii", "--charset", "US-ASCII",
                "--input", input.toString(), "--output", output.toString()));
        byte[] imported = Files.readAllBytes(output);
        assertEquals(50, imported.length);
        assertArrayEquals("              ".getBytes(StandardCharsets.US_ASCII), Arrays.copyOfRange(imported, 36, 50));
    }

    @Test
    void rejectsSamePathAndUnexpectedOptionsAsUsageErrors() throws Exception {
        Path input = temporaryDirectory.resolve("cards.dat");
        Files.write(input, cardRecord());
        assertEquals(CardRecordCli.USAGE_ERROR, run("round-trip", "--type", "card", "--charset", "US-ASCII",
                "--input", input.toString(), "--output", input.toString()));
        assertEquals(CardRecordCli.USAGE_ERROR, run("validate", "--type", "card", "--charset", "US-ASCII",
                "--input", input.toString(), "--unknown", "value"));
    }

    @Test
    void returnsStableDataExitWithoutDisclosingRecordBytes() throws Exception {
        byte[] invalid = cardRecord();
        byte[] secret = "SENSITIVE-CARD!!".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(secret, 0, invalid, 0, secret.length);
        invalid[16] = (byte) 'X';
        Path input = temporaryDirectory.resolve("bad.dat");
        Files.write(input, invalid);
        ByteArrayOutputStream diagnostics = new ByteArrayOutputStream();
        int exit = CardRecordCli.run(new String[] {"validate", "--type", "card", "--charset", "US-ASCII",
                "--input", input.toString()}, new PrintStream(diagnostics, true, StandardCharsets.UTF_8));
        assertEquals(CardRecordCli.DATA_ERROR, exit);
        String message = diagnostics.toString(StandardCharsets.UTF_8);
        assertFalse(message.contains("SENSITIVE"));
        assertFalse(message.contains(input.toString()));
    }

    @Test
    void distinguishesIoFailures() {
        assertEquals(CardRecordCli.IO_ERROR, run("validate", "--type", "card", "--charset", "US-ASCII",
                "--input", temporaryDirectory.resolve("missing.dat").toString()));
    }

    private static int run(String... args) {
        return CardRecordCli.run(args, new PrintStream(new ByteArrayOutputStream()));
    }

    private static byte[] cardRecord() {
        byte[] record = new byte[150];
        Arrays.fill(record, (byte) ' ');
        System.arraycopy("1234567890123456".getBytes(StandardCharsets.US_ASCII), 0, record, 0, 16);
        System.arraycopy("12345678901".getBytes(StandardCharsets.US_ASCII), 0, record, 16, 11);
        System.arraycopy("123".getBytes(StandardCharsets.US_ASCII), 0, record, 27, 3);
        return record;
    }
}
