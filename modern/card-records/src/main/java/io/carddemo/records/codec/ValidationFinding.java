package io.carddemo.records.codec;

/** Redacted field-policy finding using a zero-based half-open byte range. */
public record ValidationFinding(Severity severity, String field, int start, int end, String reason) {
    public enum Severity { ERROR }
}
