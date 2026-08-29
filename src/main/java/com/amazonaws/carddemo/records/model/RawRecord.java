package com.amazonaws.carddemo.records.model;

import com.amazonaws.carddemo.records.layout.Field;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public abstract class RawRecord {
    private final byte[] image;
    protected RawRecord(byte[] image) { this.image = Arrays.copyOf(image, image.length); }
    public final byte[] serialize() { return Arrays.copyOf(image, image.length); }
    protected final String ascii(Field field) {
        return new String(image, field.offset(), field.length(), StandardCharsets.US_ASCII);
    }
}
