package com.amazonaws.carddemo.cardrecord.codec;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.amazonaws.carddemo.cardrecord.model.CardRecord;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CardRecordCodecTest {
    private final CardRecordCodec codec = new CardRecordCodec();

    @Test
    void roundTripsEveryByteRangeIncludingOpaqueFiller() {
        byte[] source = asciiCard();
        for (int i = 91; i < source.length; i++) source[i] = (byte) (i + 31);

        CardRecord parsed = codec.parse(source, StandardCharsets.ISO_8859_1);

        assertArrayEquals(source, codec.serialize(parsed, StandardCharsets.ISO_8859_1));
        assertEquals("12345678901", parsed.accountId());
        assertEquals("987", parsed.cvvCode());
        assertEquals(150, codec.recordLength());
    }

    @Test
    void roundTripsUnderExplicitEbcdicCharset() {
        Charset ebcdic = Charset.forName("IBM1047");
        CardRecord value = new CardRecord(
                "CARD-NUMBER-0001", "12345678901", "987", "NAME" + " ".repeat(46),
                "2030-12   ", "Y", "\u00a7".repeat(59).getBytes(ebcdic));
        byte[] encoded = codec.serialize(value, ebcdic);
        assertArrayEquals(encoded, codec.serialize(codec.parse(encoded, ebcdic), ebcdic));
    }

    @Test
    void rejectsBothWrongLengthsAndAllNumericFieldViolationsWithoutValues() {
        assertThrows(IllegalArgumentException.class,
                () -> codec.parse(new byte[149], StandardCharsets.US_ASCII));
        assertThrows(IllegalArgumentException.class,
                () -> codec.parse(new byte[151], StandardCharsets.US_ASCII));

        byte[] badAccount = asciiCard();
        badAccount[16] = 'X';
        IllegalArgumentException accountError = assertThrows(IllegalArgumentException.class,
                () -> codec.parse(badAccount, StandardCharsets.US_ASCII));
        assertEquals("invalid fixed-width record field 'accountId': PIC 9 validation failed", accountError.getMessage());

        byte[] badCvv = asciiCard();
        badCvv[29] = 'X';
        IllegalArgumentException cvvError = assertThrows(IllegalArgumentException.class,
                () -> codec.parse(badCvv, StandardCharsets.US_ASCII));
        assertFalse(cvvError.getMessage().contains("12345678901"));
        assertFalse(cvvError.getMessage().contains("987"));
    }

    @Test
    void rejectsVariableWidthCharsetAndUnencodableText() {
        assertThrows(IllegalArgumentException.class, () -> codec.parse(asciiCard(), StandardCharsets.UTF_8));
        CardRecord unencodable = new CardRecord(
                "\u20ac" + " ".repeat(15), "12345678901", "987", " ".repeat(50), " ".repeat(10), "Y", new byte[59]);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> codec.serialize(unencodable, StandardCharsets.US_ASCII));
        assertFalse(error.getMessage().contains("\u20ac"));
    }

    @Test
    void rejectsSingleByteCharsetAliasBytesThatCannotRoundTrip() {
        Charset ibm037 = Charset.forName("IBM037");
        byte[] source = " ".repeat(150).getBytes(ibm037);
        putEncoded(source, 16, "12345678901", ibm037);
        putEncoded(source, 27, "987", ibm037);
        source[0] = 0x25;
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> codec.parse(source, ibm037));
        assertEquals("invalid fixed-width record field 'cardNumber': "
                + "bytes are not reversible in the selected charset", error.getMessage());
    }

    @Test
    void rejectsSerializedWidthAndNumericErrors() {
        CardRecord wrongWidth = new CardRecord(
                "short", "12345678901", "987", " ".repeat(50), " ".repeat(10), "Y", new byte[59]);
        assertThrows(IllegalArgumentException.class, () -> codec.serialize(wrongWidth, StandardCharsets.US_ASCII));
        CardRecord nonNumeric = new CardRecord(
                " ".repeat(16), "1234567890X", "987", " ".repeat(50), " ".repeat(10), "Y", new byte[59]);
        assertThrows(IllegalArgumentException.class, () -> codec.serialize(nonNumeric, StandardCharsets.US_ASCII));
    }

    @Test
    void modelDefensivelyCopiesFillerAndRedactsToString() {
        byte[] filler = new byte[59];
        CardRecord value = new CardRecord(
                " ".repeat(16), "12345678901", "987", " ".repeat(50), " ".repeat(10), "Y", filler);
        filler[0] = 42;
        byte[] returned = value.filler();
        returned[1] = 42;
        assertArrayEquals(new byte[59], value.filler());
        assertFalse(value.toString().contains("12345678901"));
        assertEquals(7, CardRecordCodec.PROVENANCE.size());
        assertEquals(91, CardRecordCodec.PROVENANCE.get(6).offset());
    }

    private static byte[] asciiCard() {
        byte[] result = new byte[150];
        Arrays.fill(result, (byte) ' ');
        put(result, 0, "CARD-NUMBER-0001");
        put(result, 16, "12345678901");
        put(result, 27, "987");
        put(result, 30, "TEST NAME");
        put(result, 80, "2030-12");
        put(result, 90, "Y");
        return result;
    }

    private static void put(byte[] target, int offset, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(bytes, 0, target, offset, bytes.length);
    }

    private static void putEncoded(byte[] target, int offset, String value, Charset charset) {
        byte[] bytes = value.getBytes(charset);
        System.arraycopy(bytes, 0, target, offset, bytes.length);
    }
}
