package com.carddemo.codec;

/** Immutable 50-byte CVACT03Y representation; raw bytes remain canonical. */
public final class CardCrossReferenceRecord implements FixedWidthRecord {
    private final RawFixedWidthRecord rawRecord;
    private CardCrossReferenceRecord(RawFixedWidthRecord rawRecord) { this.rawRecord = rawRecord; }
    static CardCrossReferenceRecord create(byte[] input) {
        return new CardCrossReferenceRecord(
                RawFixedWidthRecord.create(input, CardCrossReferenceLayout.LENGTH, CardCrossReferenceLayout.FIELDS));
    }
    @Override public byte[] rawBytes() { return rawRecord.rawBytes(); }
    @Override public byte[] fieldBytes(String javaField) { return rawRecord.fieldBytes(javaField); }
}
