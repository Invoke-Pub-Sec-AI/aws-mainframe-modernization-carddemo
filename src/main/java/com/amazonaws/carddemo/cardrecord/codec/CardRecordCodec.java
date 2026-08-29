package com.amazonaws.carddemo.cardrecord.codec;

import com.amazonaws.carddemo.cardrecord.model.CardRecord;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Codec for CVACT02Y. Offsets and lengths are bytes, not characters. */
public final class CardRecordCodec implements FixedWidthCodec<CardRecord> {
    public static final int RECORD_LENGTH = 150;
    private static final int FILLER_LENGTH = 59;
    private static final String ACCOUNT_ID = "accountId";
    private static final String CVV_CODE = "cvvCode";
    public static final List<FieldProvenance> PROVENANCE = List.of(
            new FieldProvenance("cardNumber", 0, 16, "PIC X(16)", "app/cpy/CVACT02Y.cpy:4-5"),
            new FieldProvenance(ACCOUNT_ID, 16, 11, "PIC 9(11)", "app/cpy/CVACT02Y.cpy:6"),
            new FieldProvenance(CVV_CODE, 27, 3, "PIC 9(03)", "app/cpy/CVACT02Y.cpy:7"),
            new FieldProvenance("embossedName", 30, 50, "PIC X(50)", "app/cpy/CVACT02Y.cpy:8"),
            new FieldProvenance("expirationDateText", 80, 10, "PIC X(10)", "app/cpy/CVACT02Y.cpy:9 (CARD-EXPIRAION-DATE)"),
            new FieldProvenance("activeStatus", 90, 1, "PIC X(01)", "app/cpy/CVACT02Y.cpy:10"),
            new FieldProvenance("filler", 91, 59, "PIC X(59)", "app/cpy/CVACT02Y.cpy:11"));

    @Override
    public int recordLength() {
        return RECORD_LENGTH;
    }

    @Override
    public CardRecord parse(byte[] record, Charset charset) {
        Objects.requireNonNull(record, "record");
        requireLength(record.length);
        byte[] digits = CodecSupport.digitBytes(charset);
        CodecSupport.requireDigits(record, 16, 11, digits, ACCOUNT_ID);
        CodecSupport.requireDigits(record, 27, 3, digits, CVV_CODE);
        return new CardRecord(
                CodecSupport.decode(record, 0, 16, charset, "cardNumber"),
                CodecSupport.decode(record, 16, 11, charset, "accountId"),
                CodecSupport.decode(record, 27, 3, charset, "cvvCode"),
                CodecSupport.decode(record, 30, 50, charset, "embossedName"),
                CodecSupport.decode(record, 80, 10, charset, "expirationDateText"),
                CodecSupport.decode(record, 90, 1, charset, "activeStatus"),
                Arrays.copyOfRange(record, 91, RECORD_LENGTH));
    }

    @Override
    public byte[] serialize(CardRecord value, Charset charset) {
        Objects.requireNonNull(value, "value");
        byte[] digits = CodecSupport.digitBytes(charset);
        byte[] result = new byte[RECORD_LENGTH];
        CodecSupport.copy(result, 0, CodecSupport.encode(value.cardNumber(), charset, "cardNumber", 16));
        CodecSupport.copy(result, 16, CodecSupport.encode(value.accountId(), charset, ACCOUNT_ID, 11));
        CodecSupport.copy(result, 27, CodecSupport.encode(value.cvvCode(), charset, CVV_CODE, 3));
        CodecSupport.copy(result, 30, CodecSupport.encode(value.embossedName(), charset, "embossedName", 50));
        CodecSupport.copy(result, 80, CodecSupport.encode(value.expirationDateText(), charset, "expirationDateText", 10));
        CodecSupport.copy(result, 90, CodecSupport.encode(value.activeStatus(), charset, "activeStatus", 1));
        byte[] filler = value.filler();
        if (filler.length != FILLER_LENGTH) {
            throw CodecSupport.invalid("filler", "width must be 59 bytes", null);
        }
        CodecSupport.copy(result, 91, filler);
        CodecSupport.requireDigits(result, 16, 11, digits, ACCOUNT_ID);
        CodecSupport.requireDigits(result, 27, 3, digits, CVV_CODE);
        return result;
    }

    private static void requireLength(int actual) {
        if (actual != RECORD_LENGTH) {
            throw new IllegalArgumentException("invalid card record length: expected 150 bytes");
        }
    }
}
