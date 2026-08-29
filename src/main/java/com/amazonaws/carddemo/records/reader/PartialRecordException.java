package com.amazonaws.carddemo.records.reader;

import java.io.IOException;

public final class PartialRecordException extends IOException {
    public PartialRecordException(int index, int expected, int actual) { super("partial record at index " + index + ": expected " + expected + " bytes, actual " + actual); }
}
