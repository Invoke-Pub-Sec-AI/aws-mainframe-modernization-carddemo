package com.amazonaws.carddemo.records.layout;

public record Field(String name, int offset, int length) {
    public Field {
        if (offset < 0 || length < 1) throw new IllegalArgumentException("invalid field bounds");
    }
}
