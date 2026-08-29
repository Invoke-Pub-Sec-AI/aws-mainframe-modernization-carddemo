package io.carddemo.records.cli;

/** Stable process statuses for the fixed-record command line interface. */
public enum ExitCode {
    SUCCESS(0),
    USAGE(2),
    INPUT_IO(3),
    TRUNCATED_RECORD(4),
    INVALID_RECORD(5),
    ENCODING(6),
    OUTPUT_IO(7);

    private final int value;

    ExitCode(int value) {
        this.value = value;
    }

    public int value() {
        return value;
    }
}
