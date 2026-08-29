package com.carddemo.codec;

import com.carddemo.codec.provenance.FieldProvenance;
import java.util.Arrays;
import java.util.List;

/** Shared immutable byte storage with validation completed before construction. */
final class RawFixedWidthRecord implements FixedWidthRecord {
    private final byte[] bytes;
    private final List<FieldProvenance> fields;

    private RawFixedWidthRecord(byte[] input, List<FieldProvenance> fields) {
        this.bytes = input.clone();
        this.fields = fields;
    }

    static RawFixedWidthRecord create(byte[] input, int requiredLength, List<FieldProvenance> fields) {
        if (input == null) {
            throw new IllegalArgumentException("Record bytes must not be null");
        }
        if (input.length != requiredLength) {
            throw new IllegalArgumentException("Record length must be exactly " + requiredLength + " bytes");
        }
        return new RawFixedWidthRecord(input, fields);
    }

    @Override public byte[] rawBytes() { return bytes.clone(); }

    @Override public byte[] fieldBytes(String javaField) {
        if (javaField == null) {
            throw new IllegalArgumentException("Field name must not be null");
        }
        return fields.stream().filter(field -> field.javaField().equals(javaField)).findFirst()
                .map(field -> Arrays.copyOfRange(bytes, field.startInclusive(), field.endExclusive()))
                .orElseThrow(() -> new IllegalArgumentException("Unknown field: " + javaField));
    }
}
