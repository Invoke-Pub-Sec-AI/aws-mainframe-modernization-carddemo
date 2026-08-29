package io.carddemo.records.xref;

import io.carddemo.records.codec.FixedWidth;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.Objects;

/** Immutable CVACT03Y value, sourced from app/cpy/CVACT03Y.cpy:2-8 and CBACT03C.cbl:29-40. */
public final class CardXrefRecord {
    private final String cardNumber, customerId, accountId;
    private final byte[] filler, original; private final Charset charset;
    CardXrefRecord(String cardNumber, String customerId, String accountId, byte[] filler, byte[] original, Charset charset) {
        this.cardNumber=Objects.requireNonNull(cardNumber); this.customerId=Objects.requireNonNull(customerId);
        this.accountId=Objects.requireNonNull(accountId); this.filler=filler.clone(); this.original=original.clone(); this.charset=charset;
    }
    String cardNumber(){return cardNumber;} public String cardNumberLastFour(){return cardNumber.substring(Math.max(0,cardNumber.length()-4));}
    public String customerId(){return customerId;} public String accountId(){return accountId;}
    public byte[] filler(){return filler.clone();} Charset charset(){return charset;} byte[] original(){return original.clone();}
    boolean unchangedFrom(CardXrefRecord d){return cardNumber.equals(d.cardNumber)&&customerId.equals(d.customerId)&&accountId.equals(d.accountId)&&Arrays.equals(filler,d.filler);}
    public CardXrefRecord withCardNumber(String v){return copy(v,customerId,accountId,filler);} public CardXrefRecord withCustomerId(String v){return copy(cardNumber,v,accountId,filler);}
    public CardXrefRecord withAccountId(String v){return copy(cardNumber,customerId,v,filler);}
    public CardXrefRecord withFiller(byte[] v){return copy(cardNumber,customerId,accountId,FixedWidth.requireBytes(v,14,"filler"));}
    private CardXrefRecord copy(String pan,String cust,String acct,byte[] fill){return new CardXrefRecord(pan,cust,acct,fill,original,charset);}
    @Override public String toString(){return "CardXrefRecord[cardNumber=REDACTED, customerId=REDACTED, accountId=REDACTED]";}
}
