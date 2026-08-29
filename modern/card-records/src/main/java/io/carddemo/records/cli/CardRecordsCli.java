package io.carddemo.records.cli;

import io.carddemo.records.card.CardRecord;
import io.carddemo.records.card.CardRecordCodec;
import io.carddemo.records.codec.CodecException;
import io.carddemo.records.codec.SupportedCharsets;
import io.carddemo.records.codec.ValidationFinding;
import io.carddemo.records.xref.CardXrefRecord;
import io.carddemo.records.xref.CardXrefRecordCodec;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Executable, strict byte-for-byte fixed-record round-trip seam. */
public final class CardRecordsCli {
    private static final String USAGE = "usage: card-records roundtrip --type card|xref --charset <name> --input <path> --output <path> [--overwrite]";
    private final FileSystemOperations files;

    public CardRecordsCli() {
        this(new FileSystemOperations.Default());
    }

    CardRecordsCli(FileSystemOperations files) {
        this.files = files;
    }

    public static void main(String[] args) {
        System.exit(new CardRecordsCli().run(args, System.out, System.err));
    }

    /** Runs without terminating the JVM, for embedding and executable tests. */
    public int run(String[] args, PrintStream stdout, PrintStream stderr) {
        Arguments arguments;
        try {
            arguments = Arguments.parse(args);
        } catch (IllegalArgumentException exception) {
            stderr.println("USAGE: " + USAGE);
            return ExitCode.USAGE.value();
        }

        Charset charset;
        try {
            charset = SupportedCharsets.require(Charset.forName(arguments.charset()));
        } catch (IllegalArgumentException exception) {
            stderr.println("ENCODING: unsupported charset");
            return ExitCode.ENCODING.value();
        }

        Path input = arguments.input().toAbsolutePath().normalize();
        Path output = arguments.output().toAbsolutePath().normalize();
        ExitCode pathStatus = validatePaths(input, output, arguments.overwrite(), stderr);
        if (pathStatus != ExitCode.SUCCESS) {
            return pathStatus.value();
        }

        Path temporary = null;
        ExitCode streamStatus;
        boolean inputOpened = false;
        try (InputStream source = files.input(input, StandardOpenOption.READ)) {
            inputOpened = true;
            temporary = createSecureTemporary(output);
            try (OutputStream destination = files.output(temporary, StandardOpenOption.WRITE)) {
                streamStatus = roundTrip(source, destination, arguments.type(), charset, stderr);
            }
        } catch (StreamFailure exception) {
            return finishFailure(exception.category, temporary, stderr);
        } catch (IOException exception) {
            ExitCode category = inputOpened ? ExitCode.OUTPUT_IO : ExitCode.INPUT_IO;
            return finishFailure(category, temporary, stderr);
        }
        if (streamStatus != ExitCode.SUCCESS) {
            return finishFailure(streamStatus, temporary, stderr);
        }
        try {
            publish(temporary, output, arguments.overwrite());
        } catch (AtomicMoveNotSupportedException exception) {
            return finishFailure(ExitCode.OUTPUT_IO, temporary, stderr);
        } catch (FileAlreadyExistsException exception) {
            return finishFailure(ExitCode.OUTPUT_IO, temporary, stderr);
        } catch (IOException exception) {
            return finishFailure(ExitCode.OUTPUT_IO, temporary, stderr);
        }
        stdout.println("SUCCESS: round-trip complete");
        return ExitCode.SUCCESS.value();
    }

    private ExitCode validatePaths(Path input, Path output, boolean overwrite, PrintStream stderr) {
        try {
            if (input.equals(output) || files.isSymbolicLink(input) || files.isSymbolicLink(output)) {
                stderr.println("USAGE: input and output must be distinct non-symlink paths");
                return ExitCode.USAGE;
            }
            if (!files.isRegularFile(input, LinkOption.NOFOLLOW_LINKS)) {
                stderr.println("INPUT_IO: input is not a regular file");
                return ExitCode.INPUT_IO;
            }
            if (files.exists(output, LinkOption.NOFOLLOW_LINKS)) {
                if (files.isSameFile(input, output)) {
                    stderr.println("USAGE: input and output alias the same file");
                    return ExitCode.USAGE;
                }
                if (!overwrite) {
                    stderr.println("OUTPUT_IO: output exists; use --overwrite");
                    return ExitCode.OUTPUT_IO;
                }
                if (!files.isRegularFile(output, LinkOption.NOFOLLOW_LINKS)) {
                    stderr.println("OUTPUT_IO: output is not a regular file");
                    return ExitCode.OUTPUT_IO;
                }
            }
            return ExitCode.SUCCESS;
        } catch (IOException exception) {
            stderr.println("INPUT_IO: unable to verify path identity");
            return ExitCode.INPUT_IO;
        }
    }

    private Path createSecureTemporary(Path output) throws IOException {
        Path parent = output.getParent();
        String prefix = "." + output.getFileName() + ".";
        try {
            FileAttribute<?> permissions = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"));
            return files.createTemp(parent, prefix, permissions);
        } catch (UnsupportedOperationException exception) {
            return files.createTemp(parent, prefix);
        }
    }

    private ExitCode roundTrip(InputStream source, OutputStream destination, RecordType type,
                               Charset charset, PrintStream stderr) {
        long ordinal = 0;
        while (true) {
            byte[] chunk;
            try {
                chunk = source.readNBytes(type.length);
            } catch (IOException exception) {
                throw new StreamFailure(ExitCode.INPUT_IO, exception);
            }
            if (chunk.length == 0) {
                return ExitCode.SUCCESS;
            }
            ordinal++;
            if (chunk.length != type.length) {
                stderr.println("TRUNCATED_RECORD: record " + ordinal + " has an incomplete fixed-width tail");
                return ExitCode.TRUNCATED_RECORD;
            }
            try {
                List<ValidationFinding> findings;
                byte[] serialized;
                if (type == RecordType.CARD) {
                    CardRecordCodec codec = new CardRecordCodec();
                    CardRecord record = codec.parse(chunk, charset);
                    findings = codec.validate(record);
                    serialized = codec.serialize(record);
                } else {
                    CardXrefRecordCodec codec = new CardXrefRecordCodec();
                    CardXrefRecord record = codec.parse(chunk, charset);
                    findings = codec.validate(record);
                    serialized = codec.serialize(record);
                }
                if (!findings.isEmpty()) {
                    ValidationFinding first = findings.getFirst();
                    stderr.println("INVALID_RECORD: record " + ordinal + ", field " + first.field()
                            + ", range [" + first.start() + "," + first.end() + ")");
                    return ExitCode.INVALID_RECORD;
                }
                try {
                    destination.write(serialized);
                } catch (IOException exception) {
                    throw new StreamFailure(ExitCode.OUTPUT_IO, exception);
                }
            } catch (CodecException exception) {
                stderr.println("ENCODING: record " + ordinal + " cannot be decoded or encoded");
                return ExitCode.ENCODING;
            }
        }
    }

    private void publish(Path temporary, Path output, boolean overwrite) throws IOException {
        if (overwrite) {
            files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } else {
            files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE);
        }
    }

    private int finishFailure(ExitCode original, Path temporary, PrintStream stderr) {
        if (temporary != null) {
            try {
                files.delete(temporary);
            } catch (IOException exception) {
                stderr.println("OUTPUT_IO: temporary output cleanup failed");
                return ExitCode.OUTPUT_IO.value();
            }
        }
        stderr.println(original.name() + ": round-trip failed");
        return original.value();
    }

    private enum RecordType {
        CARD(CardRecordCodec.RECORD_LENGTH), XREF(CardXrefRecordCodec.RECORD_LENGTH);
        private final int length;
        RecordType(int length) { this.length = length; }
    }

    private static final class StreamFailure extends RuntimeException {
        private final ExitCode category;
        private StreamFailure(ExitCode category, IOException cause) {
            super(category.name(), cause);
            this.category = category;
        }
    }

    private record Arguments(RecordType type, String charset, Path input, Path output, boolean overwrite) {
        private static Arguments parse(String[] args) {
            if (args == null || args.length < 9 || !"roundtrip".equals(args[0])) {
                throw new IllegalArgumentException("invalid arguments");
            }
            Map<String, String> values = new HashMap<>();
            boolean overwrite = false;
            for (int index = 1; index < args.length; index++) {
                String option = args[index];
                if ("--overwrite".equals(option)) {
                    if (overwrite) throw new IllegalArgumentException("duplicate option");
                    overwrite = true;
                } else {
                    if (!(option.equals("--type") || option.equals("--charset") || option.equals("--input") || option.equals("--output"))
                            || index + 1 >= args.length || values.put(option, args[++index]) != null) {
                        throw new IllegalArgumentException("invalid option");
                    }
                }
            }
            RecordType type = switch (required(values, "--type")) {
                case "card" -> RecordType.CARD;
                case "xref" -> RecordType.XREF;
                default -> throw new IllegalArgumentException("invalid type");
            };
            return new Arguments(type, required(values, "--charset"), Path.of(required(values, "--input")),
                    Path.of(required(values, "--output")), overwrite);
        }

        private static String required(Map<String, String> values, String name) {
            String value = values.get(name);
            if (value == null || value.isBlank()) throw new IllegalArgumentException("missing option");
            return value;
        }
    }
}
