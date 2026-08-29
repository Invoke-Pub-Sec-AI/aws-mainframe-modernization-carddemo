package com.carddemo.codec;

/** Immutable 50-byte CVACT03Y representation; raw bytes remain canonical. */
public final class CardCrossReferenceRecord extends AbstractFixedWidthRecord {
    CardCrossReferenceRecord(byte[] input) { super(input, CardCrossReferenceLayout.LENGTH, CardCrossReferenceLayout.FIELDS); }
}
