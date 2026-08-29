package io.carddemo.records.codec;

/** A structural codec failure. Messages intentionally never contain record data. */
public final class CodecException extends IllegalArgumentException {
    public enum Category { LENGTH, CHARSET, ENCODING }

    private final Category category;

    public CodecException(Category category, String message) {
        super(message);
        this.category = category;
    }

    public CodecException(Category category, String message, Throwable cause) {
        super(message, cause);
        this.category = category;
    }

    public Category category() { return category; }
}
