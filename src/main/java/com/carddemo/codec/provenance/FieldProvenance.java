package com.carddemo.codec.provenance;

/** Source-linked, byte-offset metadata; it never carries field values. */
public record FieldProvenance(
        String recordKind,
        String javaField,
        String legacyField,
        int startInclusive,
        int endExclusive,
        String legacySourcePath,
        int legacySourceLine) {
    public FieldProvenance {
        if (recordKind == null || javaField == null || legacyField == null || legacySourcePath == null
                || startInclusive < 0 || endExclusive <= startInclusive || legacySourceLine < 1) {
            throw new IllegalArgumentException("Invalid field provenance metadata");
        }
    }

    public int length() {
        return endExclusive - startInclusive;
    }
}
