package com.carddemo.codec;

import static org.junit.jupiter.api.Assertions.*;
import com.carddemo.codec.provenance.FieldProvenance;
import com.carddemo.codec.validation.CardRecordValidator;
import com.carddemo.codec.validation.ValidationProfile;
import java.util.List;
import org.junit.jupiter.api.Test;

class CardRecordCodecTest {
    @Test void cardRoundTripsByteExactlyIncludingFillerAndNonTextBytes() {
        byte[] source = bytes(CardRecordLayout.LENGTH);
        source[0] = (byte) 0xFF; source[91] = 0; source[149] = (byte) 0x80;
        assertArrayEquals(source, CardRecordCodec.serialize(CardRecordCodec.parse(source)));
    }
    @Test void xrefRoundTripsByteExactlyIncludingFillerAndNonTextBytes() {
        byte[] source = bytes(CardCrossReferenceLayout.LENGTH);
        source[0] = (byte) 0xFE; source[36] = 0; source[49] = (byte) 0x81;
        assertArrayEquals(source, CardCrossReferenceCodec.serialize(CardCrossReferenceCodec.parse(source)));
    }
    @Test void parsingAndOutputAreDefensiveCopies() {
        byte[] source = bytes(CardRecordLayout.LENGTH); CardRecord record = CardRecordCodec.parse(source);
        source[0] = 99; assertNotEquals(99, record.rawBytes()[0]);
        byte[] serialized = CardRecordCodec.serialize(record); serialized[1] = 98;
        assertNotEquals(98, record.rawBytes()[1]);
    }
    @Test void rejectsNullAndIncorrectLengthsWithoutPadding() {
        assertThrows(IllegalArgumentException.class, () -> CardRecordCodec.parse(null));
        assertThrows(IllegalArgumentException.class, () -> CardCrossReferenceCodec.parse(null));
        assertThrows(IllegalArgumentException.class, () -> CardRecordCodec.parse(new byte[149]));
        assertThrows(IllegalArgumentException.class, () -> CardRecordCodec.parse(new byte[151]));
        assertThrows(IllegalArgumentException.class, () -> CardCrossReferenceCodec.parse(new byte[49]));
        assertThrows(IllegalArgumentException.class, () -> CardCrossReferenceCodec.parse(new byte[51]));
    }
    @Test void codecsRejectNullRecordsForSerialization() {
        assertThrows(IllegalArgumentException.class, () -> CardRecordCodec.serialize(null));
        assertThrows(IllegalArgumentException.class, () -> CardCrossReferenceCodec.serialize(null));
    }
    @Test void fieldBytesReturnsValidIndependentSlicesAndRejectsInvalidNames() {
        byte[] source = bytes(CardRecordLayout.LENGTH); CardRecord record = CardRecordCodec.parse(source);
        assertArrayEquals(java.util.Arrays.copyOfRange(source, 0, 16), record.fieldBytes("cardNumber"));
        byte[] field = record.fieldBytes("filler"); field[0] = 99;
        assertNotEquals(99, record.fieldBytes("filler")[0]);
        assertThrows(IllegalArgumentException.class, () -> record.fieldBytes(null));
        assertThrows(IllegalArgumentException.class, () -> record.fieldBytes("missing"));
    }
    @Test void validatorRejectsNullRecordOrProfile() {
        CardRecord card = CardRecordCodec.parse(bytes(CardRecordLayout.LENGTH));
        CardCrossReferenceRecord xref = CardCrossReferenceCodec.parse(bytes(CardCrossReferenceLayout.LENGTH));
        assertThrows(IllegalArgumentException.class, () -> CardRecordValidator.validate((CardRecord) null, ValidationProfile.NONE));
        assertThrows(IllegalArgumentException.class, () -> CardRecordValidator.validate(card, null));
        assertThrows(IllegalArgumentException.class, () -> CardRecordValidator.validate((CardCrossReferenceRecord) null, ValidationProfile.NONE));
        assertThrows(IllegalArgumentException.class, () -> CardRecordValidator.validate(xref, null));
    }
    @Test void asciiPic9IsOptInAndReportsValueFreeProvenance() {
        byte[] source = bytes(CardRecordLayout.LENGTH); fillAsciiDigits(source, 16, 30);
        CardRecord valid = CardRecordCodec.parse(source);
        assertTrue(CardRecordValidator.validate(valid, ValidationProfile.ASCII_PIC_9).isEmpty());
        source[18] = (byte) 0xF1;
        var errors = CardRecordValidator.validate(CardRecordCodec.parse(source), ValidationProfile.ASCII_PIC_9);
        assertEquals(1, errors.size()); assertEquals("accountId", errors.getFirst().field());
        assertEquals("ASCII_PIC_9", errors.getFirst().ruleId());
        assertTrue(CardRecordValidator.validate(CardRecordCodec.parse(source), ValidationProfile.NONE).isEmpty());
    }
    @Test void asciiPic9AlsoValidatesBothXrefNumericFields() {
        byte[] source = bytes(CardCrossReferenceLayout.LENGTH); fillAsciiDigits(source, 16, 36);
        assertTrue(CardRecordValidator.validate(CardCrossReferenceCodec.parse(source), ValidationProfile.ASCII_PIC_9).isEmpty());
        source[16] = 'A'; source[25] = 'B';
        var errors = CardRecordValidator.validate(CardCrossReferenceCodec.parse(source), ValidationProfile.ASCII_PIC_9);
        assertEquals(List.of("customerId", "accountId"), errors.stream().map(error -> error.field()).toList());
    }
    @Test void provenanceIsCompleteContiguousAndRetainsSourceSpelling() {
        assertLayout(CardRecordLayout.FIELDS, CardRecordLayout.LENGTH);
        assertLayout(CardCrossReferenceLayout.FIELDS, CardCrossReferenceLayout.LENGTH);
        assertEquals("CARD-EXPIRAION-DATE", CardRecordLayout.FIELDS.get(4).legacyField());
    }
    private static void assertLayout(List<FieldProvenance> fields, int length) {
        int next = 0; for (FieldProvenance field : fields) { assertEquals(next, field.startInclusive()); next = field.endExclusive(); }
        assertEquals(length, next);
    }
    private static byte[] bytes(int length) { byte[] bytes = new byte[length]; for (int i = 0; i < length; i++) bytes[i] = (byte) (i + 1); return bytes; }
    private static void fillAsciiDigits(byte[] bytes, int start, int end) { for (int i = start; i < end; i++) bytes[i] = (byte) ('0' + (i % 10)); }
}
