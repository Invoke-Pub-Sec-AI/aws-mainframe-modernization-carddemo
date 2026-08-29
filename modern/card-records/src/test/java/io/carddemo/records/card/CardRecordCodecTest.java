package io.carddemo.records.card;

import io.carddemo.records.codec.CodecException;
import io.carddemo.records.codec.SupportedCharsets;
import io.carddemo.records.codec.ValidationFinding;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class CardRecordCodecTest {
    private final CardRecordCodec codec = new CardRecordCodec();
    private static byte[] record(String account, String cvv) {
        return ("4999999999999999" + account + cvv + "SENTINEL NAME".formatted() + " ".repeat(37)
                + "2026-12-31" + "Y" + "opaque filler" + " ".repeat(46)).getBytes(StandardCharsets.US_ASCII);
    }

    @Test void mapsEveryDeclaredBoundaryAndPreservesLeadingZeroes() {
        byte[] bytes = record("00000000123", "007");
        CardRecord value = codec.parse(bytes, SupportedCharsets.ascii());
        assertAll(() -> assertEquals("4999999999999999", value.cardNumber()),
                () -> assertEquals("9999", value.cardNumberLastFour()),
                () -> assertEquals("00000000123", value.accountId()), () -> assertEquals("007", value.cvv()),
                () -> assertEquals("SENTINEL NAME" + " ".repeat(37), value.embossedName()),
                () -> assertEquals("2026-12-31", value.expirationDate()), () -> assertEquals("Y", value.activeStatus()),
                () -> assertEquals(59, value.filler().length), () -> assertArrayEquals(bytes, codec.serialize(value)),
                () -> assertTrue(codec.validate(value).isEmpty()));
    }

    @Test void inputAndFillerAreDefensivelyCopied() {
        byte[] bytes = record("00000000123", "007"); CardRecord value = codec.parse(bytes, SupportedCharsets.ascii());
        byte first = codec.serialize(value)[0]; bytes[0] = 'X'; byte[] filler = value.filler(); filler[0] = 'X';
        byte[] editedFiller = value.filler(); CardRecord edited = value.withFiller(editedFiller); editedFiller[0] = 'X';
        assertEquals(first, codec.serialize(value)[0]); assertNotEquals('X', value.filler()[0]);
        assertNotEquals('X', edited.filler()[0]);
    }

    @Test void policyFindingsDoNotPreventLosslessParsing() {
        byte[] bytes = record("00000A00123", "0?7"); CardRecord value = codec.parse(bytes, SupportedCharsets.ascii());
        assertArrayEquals(bytes, codec.serialize(value));
        assertEquals(Arrays.asList("accountId", "cvv"), codec.validate(value).stream().map(ValidationFinding::field).toList());
        assertTrue(codec.validate(value).stream().allMatch(f -> f.severity() == ValidationFinding.Severity.ERROR));
    }

    @Test void rejectsWrongLengthsUnsupportedCharsetAndUndecodableAscii() {
        assertEquals(CodecException.Category.LENGTH, assertThrows(CodecException.class,
                () -> codec.parse(new byte[149], SupportedCharsets.ascii())).category());
        assertEquals(CodecException.Category.CHARSET, assertThrows(CodecException.class,
                () -> codec.parse(new byte[150], StandardCharsets.UTF_8)).category());
        byte[] bytes=record("00000000123","007"); bytes[40]=(byte)0xff;
        assertEquals(CodecException.Category.ENCODING, assertThrows(CodecException.class,
                () -> codec.parse(bytes, SupportedCharsets.ascii())).category());
    }

    @Test void editsAreWidthAndEncodingStrictAndPreserveOtherBytes() {
        CardRecord value=codec.parse(record("00000000123","007"),SupportedCharsets.ascii());
        byte[] changed=codec.serialize(value.withAccountId("00000000456"));
        assertEquals("00000000456",new String(changed,16,11,StandardCharsets.US_ASCII));
        assertThrows(CodecException.class,()->codec.serialize(value.withCvv("12")));
        assertEquals(CodecException.Category.ENCODING,assertThrows(CodecException.class,
                ()->codec.serialize(value.withEmbossedName("é"+" ".repeat(49)))).category());
    }

    @Test void editedFillerMustHaveExactlyFiftyNineBytes() {
        CardRecord value=codec.parse(record("00000000123","007"),SupportedCharsets.ascii());
        for (byte[] filler : new byte[][] { new byte[58], new byte[60] }) {
            CodecException error=assertThrows(CodecException.class,()->value.withFiller(filler));
            assertEquals(CodecException.Category.LENGTH,error.category());
            assertEquals("filler has wrong byte length",error.getMessage());
        }
        CodecException nullError=assertThrows(CodecException.class,()->value.withFiller(null));
        assertEquals(CodecException.Category.LENGTH,nullError.category());
        assertEquals("filler bytes are required",nullError.getMessage());
    }

    @Test void renderingAndErrorsRedactSensitiveValues() {
        CardRecord value=codec.parse(record("00000000123","987"),SupportedCharsets.ascii());
        assertFalse(value.toString().contains("4999999999999999")); assertFalse(value.toString().contains("987"));
        String error=assertThrows(CodecException.class,()->codec.serialize(value.withCvv("9876"))).getMessage();
        assertFalse(error.contains("9876")); assertFalse(error.contains("4999999999999999"));
    }

    @Test void sensitiveAccessorsAreNotPublic() throws NoSuchMethodException {
        assertFalse(java.lang.reflect.Modifier.isPublic(CardRecord.class.getDeclaredMethod("cardNumber").getModifiers()));
        assertFalse(java.lang.reflect.Modifier.isPublic(CardRecord.class.getDeclaredMethod("cvv").getModifiers()));
    }
}
