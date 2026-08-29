package com.carddemo.codec;

/** Parses and serializes CVACT03Y without decoding, trimming, padding, or mutation. */
public final class CardCrossReferenceCodec {
    private CardCrossReferenceCodec() { }
    public static CardCrossReferenceRecord parse(byte[] input) { return CardCrossReferenceRecord.create(input); }
    public static byte[] serialize(CardCrossReferenceRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("Card cross-reference record must not be null");
        }
        return record.rawBytes();
    }
}
