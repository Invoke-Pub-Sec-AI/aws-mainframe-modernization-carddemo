package io.carddemo.records.xref;

import io.carddemo.records.codec.CodecException;
import io.carddemo.records.codec.SupportedCharsets;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class CardXrefRecordCodecTest {
    private final CardXrefRecordCodec codec=new CardXrefRecordCodec();
    private static byte[] record(String customer,String account){return ("4999999999999999"+customer+account+"xref filler   ").getBytes(StandardCharsets.US_ASCII);}
    @Test void mapsAllBoundariesAndRoundTrips(){byte[] b=record("000000123","00000000456");CardXrefRecord r=codec.parse(b,SupportedCharsets.ascii());
        assertAll(()->assertEquals("4999999999999999",r.cardNumber()),()->assertEquals("000000123",r.customerId()),
                ()->assertEquals("9999",r.cardNumberLastFour()),
                ()->assertEquals("00000000456",r.accountId()),()->assertEquals(14,r.filler().length),()->assertArrayEquals(b,codec.serialize(r)),()->assertTrue(codec.validate(r).isEmpty()));}
    @Test void reportsBothNumericFieldsButStillRoundTrips(){byte[] b=record("00000A123","00000000?56");CardXrefRecord r=codec.parse(b,SupportedCharsets.ascii());
        assertArrayEquals(b,codec.serialize(r));assertEquals(Arrays.asList("customerId","accountId"),codec.validate(r).stream().map(f->f.field()).toList());}
    @Test void enforcesLengthAndEditedWidths(){CardXrefRecord r=codec.parse(record("000000123","00000000456"),SupportedCharsets.ascii());
        assertThrows(CodecException.class,()->codec.parse(new byte[36],SupportedCharsets.ascii()));
        assertEquals("000000789",new String(codec.serialize(r.withCustomerId("000000789")),16,9,StandardCharsets.US_ASCII));
        assertThrows(CodecException.class,()->codec.serialize(r.withAccountId("1")));}
    @Test void copiesFillerAndRedactsRendering(){CardXrefRecord r=codec.parse(record("000000123","00000000456"),SupportedCharsets.ascii());byte[] f=r.filler();f[0]='X';
        assertNotEquals('X',r.filler()[0]);assertFalse(r.toString().contains("4999999999999999"));}
    @Test void editedFillerMustHaveExactlyFourteenBytesAndIsCopied(){CardXrefRecord r=codec.parse(record("000000123","00000000456"),SupportedCharsets.ascii());
        for(byte[] filler:new byte[][]{new byte[13],new byte[15]}){CodecException error=assertThrows(CodecException.class,()->r.withFiller(filler));
            assertEquals(CodecException.Category.LENGTH,error.category());assertEquals("filler has wrong byte length",error.getMessage());}
        CodecException nullError=assertThrows(CodecException.class,()->r.withFiller(null));assertEquals(CodecException.Category.LENGTH,nullError.category());
        assertEquals("filler bytes are required",nullError.getMessage());byte[] filler=r.filler();CardXrefRecord edited=r.withFiller(filler);filler[0]='X';assertNotEquals('X',edited.filler()[0]);}
    @Test void unmappableEditedTextHasStableRedactedError(){CardXrefRecord r=codec.parse(record("000000123","00000000456"),SupportedCharsets.ascii());
        CodecException error=assertThrows(CodecException.class,()->codec.serialize(r.withCustomerId("é"+" ".repeat(8))));
        assertEquals(CodecException.Category.ENCODING,error.category());assertEquals("customerId cannot be encoded",error.getMessage());assertFalse(error.getMessage().contains("é"));}
    @Test void fullPanAccessorIsNotPublic() throws NoSuchMethodException {assertFalse(java.lang.reflect.Modifier.isPublic(CardXrefRecord.class.getDeclaredMethod("cardNumber").getModifiers()));}
}
