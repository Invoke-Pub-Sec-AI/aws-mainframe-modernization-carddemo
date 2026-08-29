package com.carddemo.codec;

/** Immutable 150-byte CVACT02Y representation; raw bytes remain canonical. */
public final class CardRecord extends AbstractFixedWidthRecord {
    CardRecord(byte[] input) { super(input, CardRecordLayout.LENGTH, CardRecordLayout.FIELDS); }
}
