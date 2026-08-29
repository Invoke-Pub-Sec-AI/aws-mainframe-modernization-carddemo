package com.amazonaws.carddemo.cardrecord;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.amazonaws.carddemo.cardrecord.codec.CardCrossReferenceRecordCodec;
import com.amazonaws.carddemo.cardrecord.codec.CardRecordCodec;
import com.amazonaws.carddemo.cardrecord.io.AsciiXrefLineImporter;
import com.amazonaws.carddemo.cardrecord.io.FixedBlockProcessor;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Structural checks over published repository fixtures; fixture values are never logged. */
class RepositoryFixtureIntegrationTest {
    private static final Path ASCII_CARDS = Path.of("app/data/ASCII/carddata.txt");
    private static final Path ASCII_XREF = Path.of("app/data/ASCII/cardxref.txt");
    private static final Path EBCDIC_CARDS = Path.of("app/data/EBCDIC/AWS.M2.CARDDEMO.CARDDATA.PS");
    private static final Path EBCDIC_XREF = Path.of("app/data/EBCDIC/AWS.M2.CARDDEMO.CARDXREF.PS");

    @Test
    void asciiCardLinesAreCanonicalRecordsAfterRemovingLineFraming() throws Exception {
        CardRecordCodec codec = new CardRecordCodec();
        List<String> lines = Files.readAllLines(ASCII_CARDS, StandardCharsets.US_ASCII);
        assertEquals(50, lines.size());
        for (String line : lines) {
            byte[] record = line.getBytes(StandardCharsets.US_ASCII);
            assertEquals(CardRecordCodec.RECORD_LENGTH, record.length);
            assertArrayEquals(record, codec.serialize(codec.parse(record, StandardCharsets.US_ASCII),
                    StandardCharsets.US_ASCII));
        }
    }

    @Test
    void asciiXrefUsesOnlyTheExplicitImporter() throws Exception {
        CardCrossReferenceRecordCodec codec = new CardCrossReferenceRecordCodec();
        ByteArrayOutputStream canonical = new ByteArrayOutputStream();
        try (InputStream input = Files.newInputStream(ASCII_XREF)) {
            long count = new AsciiXrefLineImporter<>(codec).process(input, StandardCharsets.US_ASCII,
                    (index, value) -> canonical.write(codec.serialize(value, StandardCharsets.US_ASCII)));
            assertEquals(50, count);
        }
        assertEquals(50 * CardCrossReferenceRecordCodec.RECORD_LENGTH, canonical.size());
    }

    @Test
    void exactEbcdicBlocksRoundTripUnderExplicitUnconfirmedIbm1047Interpretation() throws Exception {
        Charset charset = Charset.forName("IBM1047");
        assertFixedBlockIdentity(EBCDIC_CARDS, charset, new CardRecordCodec(), 50);
        assertFixedBlockIdentity(EBCDIC_XREF, charset, new CardCrossReferenceRecordCodec(), 50);
    }

    private static <T> void assertFixedBlockIdentity(Path path, Charset charset,
                                                      com.amazonaws.carddemo.cardrecord.codec.FixedWidthCodec<T> codec,
                                                      long expectedCount) throws Exception {
        byte[] source = Files.readAllBytes(path);
        ByteArrayOutputStream copy = new ByteArrayOutputStream(source.length);
        long count;
        try (InputStream input = Files.newInputStream(path)) {
            count = new FixedBlockProcessor<>(codec).process(input, charset,
                    (index, value) -> copy.write(codec.serialize(value, charset)));
        }
        assertEquals(expectedCount, count);
        assertArrayEquals(source, copy.toByteArray());
    }
}
