package com.carddemo.codec;

/** Immutable 150-byte CVACT02Y representation; raw bytes remain canonical. */
public final class CardRecord implements FixedWidthRecord {
    private final RawFixedWidthRecord rawRecord;
    private CardRecord(RawFixedWidthRecord rawRecord) { this.rawRecord = rawRecord; }
    static CardRecord create(byte[] input) {
        return new CardRecord(RawFixedWidthRecord.create(input, CardRecordLayout.LENGTH, CardRecordLayout.FIELDS));
    }
    @Override public byte[] rawBytes() { return rawRecord.rawBytes(); }
    @Override public byte[] fieldBytes(String javaField) { return rawRecord.fieldBytes(javaField); }
}
