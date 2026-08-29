package com.carddemo.codec;

/** Parses and serializes CVACT02Y without decoding, trimming, padding, or mutation. */
public final class CardRecordCodec {
    private CardRecordCodec() { }
    public static CardRecord parse(byte[] input) { return CardRecord.create(input); }
    public static byte[] serialize(CardRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("Card record must not be null");
        }
        return record.rawBytes();
    }
}
