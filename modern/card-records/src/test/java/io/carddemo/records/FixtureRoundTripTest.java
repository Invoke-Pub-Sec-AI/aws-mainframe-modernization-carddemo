package io.carddemo.records;

import io.carddemo.records.card.CardRecordCodec;
import io.carddemo.records.codec.SupportedCharsets;
import io.carddemo.records.xref.CardXrefRecordCodec;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class FixtureRoundTripTest {
    private static final Path DATA=Path.of("../../app/data/EBCDIC");
    @Test void allFiftyCardRecordsRoundTripByteExactly() throws IOException {
        byte[] all=Files.readAllBytes(DATA.resolve("AWS.M2.CARDDEMO.CARDDATA.PS"));assertEquals(7_500,all.length);CardRecordCodec codec=new CardRecordCodec();
        for(int i=0;i<50;i++){byte[] source=Arrays.copyOfRange(all,i*150,(i+1)*150);assertArrayEquals(source,codec.serialize(codec.parse(source,SupportedCharsets.ibm1047())),"record "+i);}
    }
    @Test void allFiftyXrefRecordsRoundTripByteExactly() throws IOException {
        byte[] all=Files.readAllBytes(DATA.resolve("AWS.M2.CARDDEMO.CARDXREF.PS"));assertEquals(2_500,all.length);CardXrefRecordCodec codec=new CardXrefRecordCodec();
        for(int i=0;i<50;i++){byte[] source=Arrays.copyOfRange(all,i*50,(i+1)*50);assertArrayEquals(source,codec.serialize(codec.parse(source,SupportedCharsets.ibm1047())),"record "+i);}
    }
}
