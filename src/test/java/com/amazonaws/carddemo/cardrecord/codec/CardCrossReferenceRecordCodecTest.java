package com.amazonaws.carddemo.cardrecord.codec;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.amazonaws.carddemo.cardrecord.model.CardCrossReferenceRecord;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CardCrossReferenceRecordCodecTest {
    private final CardCrossReferenceRecordCodec codec = new CardCrossReferenceRecordCodec();

    @Test
    void roundTripsCanonicalAsciiRecordWithOpaqueFiller() {
        byte[] source = asciiXref();
        for (int i = 36; i < source.length; i++) source[i] = (byte) (128 + i);
        CardCrossReferenceRecord parsed = codec.parse(source, StandardCharsets.ISO_8859_1);
        assertArrayEquals(source, codec.serialize(parsed, StandardCharsets.ISO_8859_1));
        assertEquals("123456789", parsed.customerId());
        assertEquals("12345678901", parsed.accountId());
    }

    @Test
    void roundTripsExplicitEbcdicRecord() {
        Charset ebcdic = Charset.forName("IBM1047");
        CardCrossReferenceRecord value = new CardCrossReferenceRecord(
                "CARD-NUMBER-0001", "123456789", "12345678901", " ".repeat(14).getBytes(ebcdic));
        byte[] bytes = codec.serialize(value, ebcdic);
        assertArrayEquals(bytes, codec.serialize(codec.parse(bytes, ebcdic), ebcdic));
    }

    @Test
    void rejectsNonCanonicalLengthsAndEachPic9Region() {
        assertThrows(IllegalArgumentException.class, () -> codec.parse(new byte[36], StandardCharsets.US_ASCII));
        assertThrows(IllegalArgumentException.class, () -> codec.parse(new byte[49], StandardCharsets.US_ASCII));
        assertThrows(IllegalArgumentException.class, () -> codec.parse(new byte[51], StandardCharsets.US_ASCII));
        byte[] customer = asciiXref();
        customer[24] = 'X';
        assertEquals("invalid fixed-width record field 'customerId': PIC 9 validation failed",
                assertThrows(IllegalArgumentException.class,
                        () -> codec.parse(customer, StandardCharsets.US_ASCII)).getMessage());
        byte[] account = asciiXref();
        account[25] = 'X';
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> codec.parse(account, StandardCharsets.US_ASCII));
        assertFalse(error.getMessage().contains("12345678901"));
    }

    @Test
    void serializationRequiresExactWidthsAndImmutableFiller() {
        byte[] filler = new byte[14];
        CardCrossReferenceRecord value = new CardCrossReferenceRecord(
                "CARD-NUMBER-0001", "123456789", "12345678901", filler);
        filler[0] = 1;
        assertArrayEquals(new byte[14], value.filler());
        assertEquals(50, codec.serialize(value, StandardCharsets.US_ASCII).length);
        assertFalse(value.toString().contains("12345678901"));
        assertThrows(IllegalArgumentException.class, () -> codec.serialize(
                new CardCrossReferenceRecord("CARD-NUMBER-0001", "12345678X", "12345678901", new byte[14]),
                StandardCharsets.US_ASCII));
        assertThrows(IllegalArgumentException.class, () -> codec.serialize(
                new CardCrossReferenceRecord("CARD-NUMBER-0001", "123456789", "12345678901", new byte[13]),
                StandardCharsets.US_ASCII));
    }

    @Test
    void exposesReviewedFieldProvenance() {
        assertEquals(4, CardCrossReferenceRecordCodec.PROVENANCE.size());
        assertEquals("app/cpy/CVACT03Y.cpy:8", CardCrossReferenceRecordCodec.PROVENANCE.get(3).source());
    }

    private static byte[] asciiXref() {
        byte[] result = new byte[50];
        Arrays.fill(result, (byte) ' ');
        put(result, 0, "CARD-NUMBER-0001");
        put(result, 16, "123456789");
        put(result, 25, "12345678901");
        return result;
    }

    private static void put(byte[] target, int offset, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, target, offset, bytes.length);
    }
}
