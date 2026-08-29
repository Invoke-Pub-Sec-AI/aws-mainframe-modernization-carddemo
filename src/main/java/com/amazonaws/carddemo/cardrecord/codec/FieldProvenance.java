package com.amazonaws.carddemo.cardrecord.codec;

import java.util.Objects;

/** Source mapping for a zero-based field range in a canonical record. */
public record FieldProvenance(String fieldName, int offset, int length, String picture, String source) {
    public FieldProvenance {
        Objects.requireNonNull(fieldName, "fieldName");
        Objects.requireNonNull(picture, "picture");
        Objects.requireNonNull(source, "source");
        if (offset < 0 || length < 1) {
            throw new IllegalArgumentException("field provenance has an invalid range");
        }
    }
}
