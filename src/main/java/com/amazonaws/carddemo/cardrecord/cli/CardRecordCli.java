package com.amazonaws.carddemo.cardrecord.cli;

import com.amazonaws.carddemo.cardrecord.codec.CardCrossReferenceRecordCodec;
import com.amazonaws.carddemo.cardrecord.codec.CardRecordCodec;
import com.amazonaws.carddemo.cardrecord.codec.FixedWidthCodec;
import com.amazonaws.carddemo.cardrecord.io.AsciiXrefLineImporter;
import com.amazonaws.carddemo.cardrecord.io.FixedBlockProcessor;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.IllegalCharsetNameException;
import java.nio.charset.UnsupportedCharsetException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;

/** Executable offline validator and byte-exact round-trip tool. */
public final class CardRecordCli {
    public static final int SUCCESS = 0;
    public static final int USAGE_ERROR = 64;
    public static final int DATA_ERROR = 65;
    public static final int IO_ERROR = 74;

    private CardRecordCli() { }

    public static void main(String[] args) {
        System.exit(run(args, System.err));
    }

    public static int run(String[] args, PrintStream diagnostics) {
        try {
            Options options = Options.parse(args);
            execute(options);
            return SUCCESS;
        } catch (UsageException | IllegalCharsetNameException | UnsupportedCharsetException
                 | InvalidPathException exception) {
            diagnostics.println("usage error: invalid command or option");
            return USAGE_ERROR;
        } catch (FixedBlockProcessor.RecordValidationException
                 | FixedBlockProcessor.TruncatedRecordException
                 | AsciiXrefLineImporter.LineFormatException exception) {
            diagnostics.println("data error: record index " + recordIndex(exception));
            return DATA_ERROR;
        } catch (IllegalArgumentException exception) {
            diagnostics.println("data error: record content or charset is invalid");
            return DATA_ERROR;
        } catch (IOException exception) {
            diagnostics.println("I/O error: operation failed");
            return IO_ERROR;
        }
    }

    private static long recordIndex(IOException exception) {
        if (exception instanceof FixedBlockProcessor.RecordValidationException value) {
            return value.recordIndex();
        }
        if (exception instanceof FixedBlockProcessor.TruncatedRecordException value) {
            return value.recordIndex();
        }
        return ((AsciiXrefLineImporter.LineFormatException) exception).recordIndex();
    }

    private static void execute(Options options) throws IOException {
        if (options.output() != null && samePath(options.input(), options.output())) {
            throw new UsageException();
        }
        if (options.type().equals("card")) {
            processCanonical(options, new CardRecordCodec());
        } else if (options.type().equals("xref")) {
            processCanonical(options, new CardCrossReferenceRecordCodec());
        } else {
            processAsciiXref(options);
        }
    }

    private static boolean samePath(Path first, Path second) throws IOException {
        Path left = first.toAbsolutePath().normalize();
        Path right = second.toAbsolutePath().normalize();
        return left.equals(right) || (Files.exists(left) && Files.exists(right) && Files.isSameFile(left, right));
    }

    private static <T> void processCanonical(Options options, FixedWidthCodec<T> codec) throws IOException {
        try (InputStream input = Files.newInputStream(options.input())) {
            if (options.output() == null) {
                new FixedBlockProcessor<>(codec).process(input, options.charset(), (index, value) -> { });
            } else {
                try (OutputStream output = newOutput(options.output())) {
                    new FixedBlockProcessor<>(codec).process(input, options.charset(),
                            (index, value) -> output.write(codec.serialize(value, options.charset())));
                }
            }
        }
    }

    private static void processAsciiXref(Options options) throws IOException {
        CardCrossReferenceRecordCodec codec = new CardCrossReferenceRecordCodec();
        try (InputStream input = Files.newInputStream(options.input())) {
            if (options.output() == null) {
                new AsciiXrefLineImporter<>(codec).process(input, options.charset(), (index, value) -> { });
            } else {
                try (OutputStream output = newOutput(options.output())) {
                    new AsciiXrefLineImporter<>(codec).process(input, options.charset(),
                            (index, value) -> output.write(codec.serialize(value, options.charset())));
                }
            }
        }
    }

    private static OutputStream newOutput(Path output) throws IOException {
        return Files.newOutputStream(output, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    }

    private record Options(String operation, String type, Charset charset, Path input, Path output) {
        static Options parse(String[] args) {
            if (args.length < 1 || (!args[0].equals("validate") && !args[0].equals("round-trip"))) {
                throw new UsageException();
            }
            Map<String, String> values = new HashMap<>();
            for (int index = 1; index < args.length; index += 2) {
                if (index + 1 >= args.length || !args[index].startsWith("--")
                        || values.put(args[index], args[index + 1]) != null) {
                    throw new UsageException();
                }
            }
            if (!values.keySet().stream().allMatch(java.util.Set.of("--type", "--charset", "--input", "--output")::contains)) {
                throw new UsageException();
            }
            String type = required(values, "--type");
            if (!java.util.Set.of("card", "xref", "xref-ascii").contains(type)) {
                throw new UsageException();
            }
            Charset charset = Charset.forName(required(values, "--charset"));
            Path input = Path.of(required(values, "--input"));
            String outputValue = values.get("--output");
            Path output = outputValue == null ? null : Path.of(outputValue);
            if ((args[0].equals("round-trip")) != (output != null)) {
                throw new UsageException();
            }
            return new Options(args[0], type, charset, input, output);
        }

        private static String required(Map<String, String> values, String key) {
            String value = values.get(key);
            if (value == null || value.isBlank()) {
                throw new UsageException();
            }
            return value;
        }
    }

    private static final class UsageException extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;
    }
}
