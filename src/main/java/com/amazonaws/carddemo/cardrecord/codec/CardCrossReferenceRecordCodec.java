package com.amazonaws.carddemo.cardrecord.codec;

import com.amazonaws.carddemo.cardrecord.model.CardCrossReferenceRecord;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Codec for the canonical 50-byte CVACT03Y record. */
public final class CardCrossReferenceRecordCodec implements FixedWidthCodec<CardCrossReferenceRecord> {
    public static final int RECORD_LENGTH = 50;
    public static final List<FieldProvenance> PROVENANCE = List.of(
            new FieldProvenance("cardNumber", 0, 16, "PIC X(16)", "app/cpy/CVACT03Y.cpy:4-5"),
            new FieldProvenance("customerId", 16, 9, "PIC 9(09)", "app/cpy/CVACT03Y.cpy:6"),
            new FieldProvenance("accountId", 25, 11, "PIC 9(11)", "app/cpy/CVACT03Y.cpy:7"),
            new FieldProvenance("filler", 36, 14, "PIC X(14)", "app/cpy/CVACT03Y.cpy:8"));

    @Override
    public int recordLength() {
        return RECORD_LENGTH;
    }

    @Override
    public CardCrossReferenceRecord parse(byte[] record, Charset charset) {
        Objects.requireNonNull(record, "record");
        if (record.length != RECORD_LENGTH) {
            throw new IllegalArgumentException("invalid card cross-reference record length: expected 50 bytes");
        }
        byte[] digits = CodecSupport.digitBytes(charset);
        CodecSupport.requireDigits(record, 16, 9, digits, "customerId");
        CodecSupport.requireDigits(record, 25, 11, digits, "accountId");
        return new CardCrossReferenceRecord(
                CodecSupport.decode(record, 0, 16, charset, "cardNumber"),
                CodecSupport.decode(record, 16, 9, charset, "customerId"),
                CodecSupport.decode(record, 25, 11, charset, "accountId"),
                Arrays.copyOfRange(record, 36, RECORD_LENGTH));
    }

    @Override
    public byte[] serialize(CardCrossReferenceRecord value, Charset charset) {
        Objects.requireNonNull(value, "value");
        byte[] digits = CodecSupport.digitBytes(charset);
        byte[] result = new byte[RECORD_LENGTH];
        CodecSupport.copy(result, 0, CodecSupport.encode(value.cardNumber(), charset, "cardNumber", 16));
        CodecSupport.copy(result, 16, CodecSupport.encode(value.customerId(), charset, "customerId", 9));
        CodecSupport.copy(result, 25, CodecSupport.encode(value.accountId(), charset, "accountId", 11));
        byte[] filler = value.filler();
        if (filler.length != 14) throw CodecSupport.invalid("filler", "width must be 14 bytes", null);
        CodecSupport.copy(result, 36, filler);
        CodecSupport.requireDigits(result, 16, 9, digits, "customerId");
        CodecSupport.requireDigits(result, 25, 11, digits, "accountId");
        return result;
    }
}
