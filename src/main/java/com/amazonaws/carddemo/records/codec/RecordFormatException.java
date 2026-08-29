package com.amazonaws.carddemo.records.codec;

public final class RecordFormatException extends IllegalArgumentException {
    public RecordFormatException(String type, int expected, Integer actual) {
        super(type + " record length: expected " + expected + ", actual " + (actual == null ? "null" : actual));
    }
}
