package com.amazonaws.carddemo.records;

import static org.junit.jupiter.api.Assertions.*;

import com.amazonaws.carddemo.records.codec.RecordFormatException;
import com.amazonaws.carddemo.records.layout.CardLayout;
import com.amazonaws.carddemo.records.layout.XrefLayout;
import com.amazonaws.carddemo.records.model.CardRecord;
import com.amazonaws.carddemo.records.model.XrefRecord;
import com.amazonaws.carddemo.records.validation.DigitValidator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class RecordContractTest {
    private static byte[] cardFixture() throws IOException {
        byte[] all = Files.readAllBytes(Path.of("app/data/ASCII/carddata.txt"));
        return Arrays.copyOf(all, CardLayout.LENGTH); // first source record, excluding LF
    }
    private static byte[] xrefFixture() throws IOException {
        String first = Files.readAllLines(Path.of("app/data/ASCII/cardxref.txt"), StandardCharsets.US_ASCII).getFirst();
        assertEquals(36, first.length(), "repository ASCII xref omits copybook filler");
        return String.format("%-50s", first).getBytes(StandardCharsets.US_ASCII);
    }
    @Test void layoutTotalsAndOffsetsAreExact() {
        assertField(CardLayout.CARD_NUMBER, 0, 16); assertField(CardLayout.ACCOUNT_ID, 16, 11);
        assertField(CardLayout.CVV, 27, 3); assertField(CardLayout.EMBOSSED_NAME, 30, 50);
        assertField(CardLayout.EXPIRATION_DATE, 80, 10); assertField(CardLayout.ACTIVE_STATUS, 90, 1);
        assertField(CardLayout.FILLER, 91, 59);
        assertField(XrefLayout.CARD_NUMBER, 0, 16); assertField(XrefLayout.CUSTOMER_ID, 16, 9);
        assertField(XrefLayout.ACCOUNT_ID, 25, 11); assertField(XrefLayout.FILLER, 36, 14);
        assertEquals(150, CardLayout.FILLER.offset() + CardLayout.FILLER.length());
        assertEquals(50, XrefLayout.FILLER.offset() + XrefLayout.FILLER.length());
        assertEquals(27, CardLayout.CVV.offset()); assertEquals(25, XrefLayout.ACCOUNT_ID.offset());
    }
    @Test void asciiCardViewsAndRoundTripAreSourceDerived() throws Exception {
        byte[] source = cardFixture(); CardRecord record = CardRecord.parse(source);
        assertEquals("d8dd6879893c006f735347a6e6cd8f43bd1dd0f8eb0b2e0bfd78d4747d334323", digest(source));
        assertEquals(16, record.cardNumberAscii().length()); assertEquals(11, record.accountIdAscii().length());
        assertEquals(3, record.cvvAscii().length()); assertArrayEquals(source, record.serialize());
        source[0] ^= 1; assertNotEquals(source[0], record.serialize()[0]);
        byte[] returned = record.serialize(); returned[1] ^= 1; assertNotEquals(returned[1], record.serialize()[1]);
        assertTrue(DigitValidator.validate(record).isEmpty());
    }
    @Test void asciiViewsDoNotTrimAndFillerRemainsOpaque() {
        byte[] image = new byte[150]; Arrays.fill(image, (byte) ' ');
        byte[] account = "00123456789".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(account, 0, image, CardLayout.ACCOUNT_ID.offset(), account.length);
        byte[] cvv = "007".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(cvv, 0, image, CardLayout.CVV.offset(), cvv.length);
        image[CardLayout.CARD_NUMBER.offset()] = ' ';
        image[CardLayout.CARD_NUMBER.offset() + 15] = ' ';
        image[CardLayout.FILLER.offset()] = (byte) 0xFF;
        CardRecord record = CardRecord.parse(image);
        assertEquals(16, record.cardNumberAscii().length());
        assertTrue(record.cardNumberAscii().startsWith(" ")); assertTrue(record.cardNumberAscii().endsWith(" "));
        assertEquals("00123456789", record.accountIdAscii()); assertEquals("007", record.cvvAscii());
        assertEquals((byte) 0xFF, record.serialize()[CardLayout.FILLER.offset()]);
    }
    @Test void paddedAsciiXrefRoundTrips() throws Exception {
        byte[] source = xrefFixture(); XrefRecord record = XrefRecord.parse(source);
        assertEquals("4ff3eb62da5b8a9e231510aec342e22e650ad0c117a3adeae428e0fd43eae48d", digest(source));
        assertEquals(9, record.customerIdAscii().length()); assertEquals(11, record.accountIdAscii().length());
        assertArrayEquals(source, record.serialize()); assertTrue(DigitValidator.validate(record).isEmpty());
    }
    @Test void opaqueRepositoryBinaryChunksRoundTripWithoutTextClaims() throws Exception {
        byte[] cards = Files.readAllBytes(Path.of("app/data/EBCDIC/AWS.M2.CARDDEMO.CARDDATA.PS"));
        byte[] xrefs = Files.readAllBytes(Path.of("app/data/EBCDIC/AWS.M2.CARDDEMO.CARDXREF.PS"));
        assertEquals(7_500, cards.length); assertEquals(2_500, xrefs.length);
        assertEquals("b5d968b6865bd48fb45928ef6cacce9b6aacdaec7b51cfcc9819b9fafcaed3e5", digest(cards));
        assertEquals("b07ab2e5fa2500501c1dcaffe478ee74c4562a290174020a093dfa6f0e6325d3", digest(xrefs));
        byte[] card = Arrays.copyOf(cards, CardLayout.LENGTH); byte[] xref = Arrays.copyOf(xrefs, XrefLayout.LENGTH);
        assertEquals("829ea24a3c28fbdbee196d4097e87426b0b66f72c0de8fce5c623ed606476a85", digest(card));
        assertEquals("c70d47d4dc3043f220944ca0bb957540d1d2069350ca6e9d4f6ccbb4515e3120", digest(xref));
        assertArrayEquals(card, CardRecord.parse(card).serialize()); assertArrayEquals(xref, XrefRecord.parse(xref).serialize());
    }
    @Test void parseRejectsNullShortAndLongButNotSemanticContent() {
        assertThrows(RecordFormatException.class, () -> CardRecord.parse(null));
        assertThrows(RecordFormatException.class, () -> CardRecord.parse(new byte[149]));
        assertThrows(RecordFormatException.class, () -> CardRecord.parse(new byte[151]));
        assertThrows(RecordFormatException.class, () -> XrefRecord.parse(null));
        assertThrows(RecordFormatException.class, () -> XrefRecord.parse(new byte[49]));
        assertThrows(RecordFormatException.class, () -> XrefRecord.parse(new byte[51]));
        byte[] malformed = new byte[150]; Arrays.fill(malformed, (byte) ' ');
        CardRecord record = assertDoesNotThrow(() -> CardRecord.parse(malformed));
        assertEquals(2, DigitValidator.validate(record).size());
    }
    @Test void validatorsReportFieldsAndOffsetsWithoutValues() throws Exception {
        byte[] card = cardFixture(); card[16] = 'X'; card[27] = 'X';
        var violations = DigitValidator.validate(CardRecord.parse(card));
        assertEquals(2, violations.size()); assertEquals("accountId", violations.getFirst().field());
        assertEquals(16, violations.getFirst().offset()); assertEquals("ASCII_DIGITS", violations.getFirst().rule());
        byte[] xref = xrefFixture(); xref[16] = 'X'; xref[25] = 'X';
        assertEquals(2, DigitValidator.validate(XrefRecord.parse(xref)).size());
    }
    private static void assertField(com.amazonaws.carddemo.records.layout.Field field, int offset, int length) {
        assertEquals(offset, field.offset()); assertEquals(length, field.length());
    }
    private static String digest(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
