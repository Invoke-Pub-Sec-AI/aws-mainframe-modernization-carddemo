package io.carddemo.records.cli;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CardRecordsCliTest {
    private static final String PAN_SENTINEL = "4111111111111111";
    private static final String CVV_SENTINEL = "987";
    private static final Path EBCDIC_FIXTURES = Path.of("../../app/data/EBCDIC");
    @TempDir Path directory;

    @Test
    void cardMultiRecordRoundTripsInOrder() throws IOException {
        byte[] first = card((byte) 'A');
        byte[] second = card((byte) 'B');
        assertSuccessfulRoundTrip("card", join(first, second), join(first, second));
    }

    @Test
    void xrefMultiRecordRoundTripsInOrder() throws IOException {
        byte[] first = xref((byte) 'C');
        byte[] second = xref((byte) 'D');
        assertSuccessfulRoundTrip("xref", join(first, second), join(first, second));
    }

    @Test
    void executableRoundTripsAllFiftyIbm1047CardFixtureRecordsByteExactly() throws IOException {
        byte[] fixture = Files.readAllBytes(EBCDIC_FIXTURES.resolve("AWS.M2.CARDDEMO.CARDDATA.PS"));
        assertEquals(7_500, fixture.length);
        Path output = directory.resolve("card-output.dat");
        Invocation result = invoke(new CardRecordsCli(), "card", "IBM1047",
                EBCDIC_FIXTURES.resolve("AWS.M2.CARDDEMO.CARDDATA.PS"), output);
        assertEquals(ExitCode.SUCCESS.value(), result.code, result.stderr);
        assertArrayEquals(fixture, Files.readAllBytes(output));
    }

    @Test
    void executableRoundTripsAllFiftyIbm1047XrefFixtureRecordsByteExactly() throws IOException {
        byte[] fixture = Files.readAllBytes(EBCDIC_FIXTURES.resolve("AWS.M2.CARDDEMO.CARDXREF.PS"));
        assertEquals(2_500, fixture.length);
        Path output = directory.resolve("xref-output.dat");
        Invocation result = invoke(new CardRecordsCli(), "xref", "IBM1047",
                EBCDIC_FIXTURES.resolve("AWS.M2.CARDDEMO.CARDXREF.PS"), output);
        assertEquals(ExitCode.SUCCESS.value(), result.code, result.stderr);
        assertArrayEquals(fixture, Files.readAllBytes(output));
    }

    @Test
    void emptyInputProducesEmptySecureOutput() throws IOException {
        Path input = write("empty.dat", new byte[0]);
        Path output = directory.resolve("result.dat");
        Invocation result = invoke(new CardRecordsCli(), "card", input, output);
        assertEquals(ExitCode.SUCCESS.value(), result.code);
        assertArrayEquals(new byte[0], Files.readAllBytes(output));
        if (Files.getFileStore(output).supportsFileAttributeView("posix")) {
            assertEquals(Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE),
                    Files.getPosixFilePermissions(output));
        }
    }

    @Test
    void truncatedTailLeavesNoFinalOrTemporaryOutput() throws IOException {
        Path input = write("input.dat", Arrays.copyOf(card((byte) 'A'), 149));
        Path output = directory.resolve("result.dat");
        Invocation result = invoke(new CardRecordsCli(), "card", input, output);
        assertEquals(ExitCode.TRUNCATED_RECORD.value(), result.code);
        assertFalse(Files.exists(output));
        assertNoTemporaryFiles(output);
    }

    @Test
    void invalidRecordLeavesAbsentFinalAbsentAndRedactsDiagnostics() throws IOException {
        byte[] invalid = card((byte) 'A');
        invalid[27] = 'X';
        Path input = write("input.dat", invalid);
        Path output = directory.resolve("result.dat");
        Invocation result = invoke(new CardRecordsCli(), "card", input, output);
        assertEquals(ExitCode.INVALID_RECORD.value(), result.code);
        assertFalse(Files.exists(output));
        assertFalse(result.allOutput().contains(PAN_SENTINEL));
        assertFalse(result.allOutput().contains(CVV_SENTINEL));
        assertFalse(result.allOutput().contains("input.dat"));
        assertNoTemporaryFiles(output);
    }

    @Test
    void failureNeverChangesPreExistingFinal() throws IOException {
        byte[] invalid = xref((byte) 'Q');
        invalid[16] = 'X';
        Path input = write("input.dat", invalid);
        byte[] original = "preserve-me".getBytes(StandardCharsets.US_ASCII);
        Path output = write("result.dat", original);
        Invocation result = invoke(new CardRecordsCli(), "xref", input, output, "--overwrite");
        assertEquals(ExitCode.INVALID_RECORD.value(), result.code);
        assertArrayEquals(original, Files.readAllBytes(output));
        assertNoTemporaryFiles(output);
    }

    @Test
    void existingOutputRequiresOverwriteAndThenReplacesAtomically() throws IOException {
        byte[] inputBytes = card((byte) 'N');
        Path input = write("input.dat", inputBytes);
        Path output = write("result.dat", "old".getBytes(StandardCharsets.US_ASCII));
        assertEquals(ExitCode.OUTPUT_IO.value(), invoke(new CardRecordsCli(), "card", input, output).code);
        assertArrayEquals("old".getBytes(StandardCharsets.US_ASCII), Files.readAllBytes(output));
        assertEquals(ExitCode.SUCCESS.value(), invoke(new CardRecordsCli(), "card", input, output, "--overwrite").code);
        assertArrayEquals(inputBytes, Files.readAllBytes(output));
    }

    @Test
    void identicalInvocationIsIdempotentWithOverwrite() throws IOException {
        byte[] bytes = xref((byte) 'I');
        Path input = write("input.dat", bytes);
        Path output = directory.resolve("result.dat");
        assertEquals(0, invoke(new CardRecordsCli(), "xref", input, output).code);
        assertEquals(0, invoke(new CardRecordsCli(), "xref", input, output, "--overwrite").code);
        assertArrayEquals(bytes, Files.readAllBytes(output));
    }

    @Test
    void normalizedAliasIsRejected() throws IOException {
        Path input = write("input.dat", card((byte) 'A'));
        Path alias = directory.resolve("nested").resolve("..").resolve("input.dat");
        Invocation result = invoke(new CardRecordsCli(), "card", input, alias, "--overwrite");
        assertEquals(ExitCode.USAGE.value(), result.code);
        assertArrayEquals(card((byte) 'A'), Files.readAllBytes(input));
    }

    @Test
    void hardLinkAliasIsRejected() throws IOException {
        Path input = write("input.dat", card((byte) 'H'));
        Path alias = directory.resolve("alias.dat");
        try { Files.createLink(alias, input); } catch (UnsupportedOperationException | IOException exception) {
            assumeTrue(false, "hard links unsupported");
        }
        assertEquals(ExitCode.USAGE.value(), invoke(new CardRecordsCli(), "card", input, alias, "--overwrite").code);
        assertArrayEquals(card((byte) 'H'), Files.readAllBytes(input));
    }

    @Test
    void inputAndOutputSymlinksAreRejected() throws IOException {
        Path input = write("input.dat", xref((byte) 'S'));
        Path inputLink = directory.resolve("input-link.dat");
        Path other = write("other.dat", new byte[] {1});
        Path outputLink = directory.resolve("output-link.dat");
        try {
            Files.createSymbolicLink(inputLink, input.getFileName());
            Files.createSymbolicLink(outputLink, other.getFileName());
        } catch (UnsupportedOperationException | IOException exception) {
            assumeTrue(false, "symbolic links unsupported");
        }
        assertEquals(ExitCode.USAGE.value(), invoke(new CardRecordsCli(), "xref", inputLink, directory.resolve("out.dat")).code);
        assertEquals(ExitCode.USAGE.value(), invoke(new CardRecordsCli(), "xref", input, outputLink, "--overwrite").code);
        assertArrayEquals(new byte[] {1}, Files.readAllBytes(other));
    }

    @Test
    void unsupportedAtomicMoveFailsClosedAndCleansTemporary() throws IOException {
        Path input = write("input.dat", card((byte) 'M'));
        Path output = directory.resolve("result.dat");
        CardRecordsCli cli = new CardRecordsCli(new DelegatingOperations() {
            @Override public void move(Path source, Path target, CopyOption... options) throws IOException {
                throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "test provider");
            }
        });
        assertEquals(ExitCode.OUTPUT_IO.value(), invoke(cli, "card", input, output).code);
        assertFalse(Files.exists(output));
        assertNoTemporaryFiles(output);
    }

    @Test
    void unsupportedCharsetAndBadCommandHaveStableCategories() throws IOException {
        Path input = write("input.dat", card((byte) 'A'));
        Path output = directory.resolve("result.dat");
        Invocation encoding = invokeRaw(new CardRecordsCli(), "roundtrip", "--type", "card", "--charset", "UTF-8",
                "--input", input.toString(), "--output", output.toString());
        assertEquals(ExitCode.ENCODING.value(), encoding.code);
        Invocation usage = invokeRaw(new CardRecordsCli(), "bad-command");
        assertEquals(ExitCode.USAGE.value(), usage.code);
    }

    @Test
    void undecodableBytesReturnEncodingWithoutPublishing() throws IOException {
        byte[] bytes = card((byte) 'A');
        bytes[30] = (byte) 0xff;
        Path input = write("input.dat", bytes);
        Path output = directory.resolve("result.dat");
        Invocation result = invoke(new CardRecordsCli(), "card", input, output);
        assertEquals(ExitCode.ENCODING.value(), result.code);
        assertFalse(Files.exists(output));
        assertFalse(result.allOutput().contains(PAN_SENTINEL));
        assertFalse(result.allOutput().contains(CVV_SENTINEL));
        assertNoTemporaryFiles(output);
    }

    @Test
    void missingInputReturnsInputIo() {
        Invocation result = invoke(new CardRecordsCli(), "card", directory.resolve("missing.dat"), directory.resolve("result.dat"));
        assertEquals(ExitCode.INPUT_IO.value(), result.code);
        assertFalse(result.allOutput().contains("missing.dat"));
    }

    @Test
    void cleanupFailureIsReportedAsOutputIoWithoutPublishingFinal() throws IOException {
        Path input = write("input.dat", Arrays.copyOf(card((byte) 'A'), 149));
        Path output = directory.resolve("result.dat");
        AtomicReference<Path> temporary = new AtomicReference<>();
        CardRecordsCli cli = new CardRecordsCli(new DelegatingOperations() {
            @Override public Path createTemp(Path parent, String prefix, FileAttribute<?>... attributes) throws IOException {
                Path created = super.createTemp(parent, prefix, attributes);
                temporary.set(created);
                return created;
            }
            @Override public void delete(Path path) throws IOException { throw new IOException("synthetic cleanup failure"); }
        });
        Invocation result = invoke(cli, "card", input, output);
        assertEquals(ExitCode.OUTPUT_IO.value(), result.code);
        assertTrue(result.stderr.contains("temporary output cleanup failed"));
        assertFalse(Files.exists(output));
        Files.deleteIfExists(temporary.get());
    }

    @Test
    void inputStreamReadFailureReturnsInputIoAndPublishesNothing() throws IOException {
        Path input = write("input.dat", card((byte) 'R'));
        Path output = directory.resolve("result.dat");
        CardRecordsCli cli = new CardRecordsCli(new DelegatingOperations() {
            @Override public InputStream input(Path path, OpenOption... options) {
                return new InputStream() {
                    @Override public int read() throws IOException { throw new IOException("synthetic read failure"); }
                };
            }
        });
        Invocation result = invoke(cli, "card", input, output);
        assertEquals(ExitCode.INPUT_IO.value(), result.code);
        assertFalse(Files.exists(output));
        assertNoTemporaryFiles(output);
    }

    @Test
    void outputStreamWriteFailureReturnsOutputIoAndPublishesNothing() throws IOException {
        Path input = write("input.dat", card((byte) 'W'));
        Path output = directory.resolve("result.dat");
        CardRecordsCli cli = new CardRecordsCli(new DelegatingOperations() {
            @Override public OutputStream output(Path path, OpenOption... options) {
                return new OutputStream() {
                    @Override public void write(int value) throws IOException { throw new IOException("synthetic write failure"); }
                };
            }
        });
        Invocation result = invoke(cli, "card", input, output);
        assertEquals(ExitCode.OUTPUT_IO.value(), result.code);
        assertFalse(Files.exists(output));
        assertNoTemporaryFiles(output);
    }

    @Test
    void temporaryOutputUsesExclusiveCreateTempSeamWithSiblingAndOpaquePrefix() throws IOException {
        Path input = write("input.dat", xref((byte) 'T'));
        Path output = directory.resolve("result.dat");
        AtomicReference<Path> requestedParent = new AtomicReference<>();
        AtomicReference<String> requestedPrefix = new AtomicReference<>();
        AtomicReference<Path> createdTemporary = new AtomicReference<>();
        int[] invocations = {0};
        CardRecordsCli cli = new CardRecordsCli(new DelegatingOperations() {
            @Override public Path createTemp(Path parent, String prefix, FileAttribute<?>... attributes) throws IOException {
                invocations[0]++;
                requestedParent.set(parent);
                requestedPrefix.set(prefix);
                Path created = super.createTemp(parent, prefix, attributes);
                createdTemporary.set(created);
                assertTrue(Files.exists(created));
                return created;
            }
        });
        Invocation result = invoke(cli, "xref", input, output);
        assertEquals(ExitCode.SUCCESS.value(), result.code, result.stderr);
        assertEquals(1, invocations[0]);
        assertEquals(output.getParent(), requestedParent.get());
        assertEquals("." + output.getFileName() + ".", requestedPrefix.get());
        assertEquals(output.getParent(), createdTemporary.get().getParent());
        assertFalse(createdTemporary.get().equals(output));
        assertArrayEquals(Files.readAllBytes(input), Files.readAllBytes(output));
    }

    private void assertSuccessfulRoundTrip(String type, byte[] inputBytes, byte[] expected) throws IOException {
        Path input = write("input.dat", inputBytes);
        Path output = directory.resolve("result.dat");
        Invocation result = invoke(new CardRecordsCli(), type, input, output);
        assertEquals(ExitCode.SUCCESS.value(), result.code, result.stderr);
        assertArrayEquals(expected, Files.readAllBytes(output));
    }

    private Invocation invoke(CardRecordsCli cli, String type, Path input, Path output, String... extra) {
        return invoke(cli, type, "US-ASCII", input, output, extra);
    }

    private Invocation invoke(CardRecordsCli cli, String type, String charset, Path input, Path output, String... extra) {
        String[] base = {"roundtrip", "--type", type, "--charset", charset, "--input", input.toString(), "--output", output.toString()};
        String[] args = Stream.concat(Arrays.stream(base), Arrays.stream(extra)).toArray(String[]::new);
        return invokeRaw(cli, args);
    }

    private Invocation invokeRaw(CardRecordsCli cli, String... args) {
        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        int code = cli.run(args, new PrintStream(stdout), new PrintStream(stderr));
        return new Invocation(code, stdout.toString(StandardCharsets.UTF_8), stderr.toString(StandardCharsets.UTF_8));
    }

    private Path write(String name, byte[] bytes) throws IOException {
        Path path = directory.resolve(name);
        Files.write(path, bytes);
        return path;
    }

    private void assertNoTemporaryFiles(Path output) throws IOException {
        try (Stream<Path> entries = Files.list(directory)) {
            assertFalse(entries.anyMatch(path -> path.getFileName().toString().startsWith("." + output.getFileName() + ".")));
        }
    }

    private static byte[] card(byte filler) {
        byte[] bytes = new byte[150];
        Arrays.fill(bytes, filler);
        put(bytes, 0, PAN_SENTINEL);
        put(bytes, 16, "00000000001");
        put(bytes, 27, CVV_SENTINEL);
        return bytes;
    }

    private static byte[] xref(byte filler) {
        byte[] bytes = new byte[50];
        Arrays.fill(bytes, filler);
        put(bytes, 0, PAN_SENTINEL);
        put(bytes, 16, "000000001");
        put(bytes, 25, "00000000001");
        return bytes;
    }

    private static void put(byte[] target, int offset, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, target, offset, bytes.length);
    }

    private static byte[] join(byte[]... arrays) {
        int length = Arrays.stream(arrays).mapToInt(array -> array.length).sum();
        byte[] joined = new byte[length];
        int offset = 0;
        for (byte[] array : arrays) { System.arraycopy(array, 0, joined, offset, array.length); offset += array.length; }
        return joined;
    }

    private record Invocation(int code, String stdout, String stderr) {
        String allOutput() { return stdout + stderr; }
    }

    private static class DelegatingOperations implements FileSystemOperations {
        private final FileSystemOperations delegate = new FileSystemOperations.Default();
        public boolean exists(Path p, LinkOption... o) { return delegate.exists(p, o); }
        public boolean isSymbolicLink(Path p) { return delegate.isSymbolicLink(p); }
        public boolean isRegularFile(Path p, LinkOption... o) { return delegate.isRegularFile(p, o); }
        public boolean isSameFile(Path a, Path b) throws IOException { return delegate.isSameFile(a, b); }
        public InputStream input(Path p, OpenOption... o) throws IOException { return delegate.input(p, o); }
        public OutputStream output(Path p, OpenOption... o) throws IOException { return delegate.output(p, o); }
        public Path createTemp(Path d, String p, FileAttribute<?>... a) throws IOException { return delegate.createTemp(d, p, a); }
        public void move(Path a, Path b, CopyOption... o) throws IOException { delegate.move(a, b, o); }
        public void delete(Path p) throws IOException { delegate.delete(p); }
    }
}
