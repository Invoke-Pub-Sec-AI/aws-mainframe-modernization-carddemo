package com.carddemo.codec;

import com.carddemo.codec.provenance.FieldProvenance;
import java.util.Arrays;
import java.util.List;

abstract sealed class AbstractFixedWidthRecord implements FixedWidthRecord permits CardRecord, CardCrossReferenceRecord {
    private final byte[] bytes;
    private final List<FieldProvenance> fields;

    AbstractFixedWidthRecord(byte[] input, int requiredLength, List<FieldProvenance> fields) {
        if (input == null) {
            throw new IllegalArgumentException("Record bytes must not be null");
        }
        if (input.length != requiredLength) {
            throw new IllegalArgumentException("Record length must be exactly " + requiredLength + " bytes");
        }
        this.bytes = input.clone();
        this.fields = fields;
    }

    @Override public final byte[] rawBytes() { return bytes.clone(); }

    @Override public final byte[] fieldBytes(String javaField) {
        if (javaField == null) {
            throw new IllegalArgumentException("Field name must not be null");
        }
        return fields.stream().filter(field -> field.javaField().equals(javaField)).findFirst()
                .map(field -> Arrays.copyOfRange(bytes, field.startInclusive(), field.endExclusive()))
                .orElseThrow(() -> new IllegalArgumentException("Unknown field: " + javaField));
    }
}
