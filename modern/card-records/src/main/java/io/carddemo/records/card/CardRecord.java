package io.carddemo.records.card;

import io.carddemo.records.codec.FixedWidth;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable CVACT02Y value. Field order and widths come from app/cpy/CVACT02Y.cpy:2-11;
 * the 150-byte record size is independently declared by app/cbl/CBACT02C.cbl:29-40.
 */
public final class CardRecord {
    private final String cardNumber, accountId, cvv, embossedName, expirationDate, activeStatus;
    private final byte[] filler, original;
    private final Charset charset;

    CardRecord(String cardNumber, String accountId, String cvv, String embossedName,
               String expirationDate, String activeStatus, byte[] filler, byte[] original, Charset charset) {
        this.cardNumber = Objects.requireNonNull(cardNumber); this.accountId = Objects.requireNonNull(accountId);
        this.cvv = Objects.requireNonNull(cvv); this.embossedName = Objects.requireNonNull(embossedName);
        this.expirationDate = Objects.requireNonNull(expirationDate); this.activeStatus = Objects.requireNonNull(activeStatus);
        this.filler = filler.clone(); this.original = original.clone(); this.charset = charset;
    }
    String cardNumber() { return cardNumber; }
    public String cardNumberLastFour() { return cardNumber.substring(Math.max(0, cardNumber.length() - 4)); }
    public String accountId() { return accountId; }
    String cvv() { return cvv; }
    public String embossedName() { return embossedName; }
    public String expirationDate() { return expirationDate; }
    public String activeStatus() { return activeStatus; }
    public byte[] filler() { return filler.clone(); }
    Charset charset() { return charset; }
    byte[] original() { return original.clone(); }
    boolean unchangedFrom(CardRecord decoded) {
        return cardNumber.equals(decoded.cardNumber) && accountId.equals(decoded.accountId) && cvv.equals(decoded.cvv)
                && embossedName.equals(decoded.embossedName) && expirationDate.equals(decoded.expirationDate)
                && activeStatus.equals(decoded.activeStatus) && Arrays.equals(filler, decoded.filler);
    }
    public CardRecord withAccountId(String value) { return copy(cardNumber, value, cvv, embossedName, expirationDate, activeStatus, filler); }
    public CardRecord withCvv(String value) { return copy(cardNumber, accountId, value, embossedName, expirationDate, activeStatus, filler); }
    public CardRecord withCardNumber(String value) { return copy(value, accountId, cvv, embossedName, expirationDate, activeStatus, filler); }
    public CardRecord withEmbossedName(String value) { return copy(cardNumber, accountId, cvv, value, expirationDate, activeStatus, filler); }
    public CardRecord withExpirationDate(String value) { return copy(cardNumber, accountId, cvv, embossedName, value, activeStatus, filler); }
    public CardRecord withActiveStatus(String value) { return copy(cardNumber, accountId, cvv, embossedName, expirationDate, value, filler); }
    public CardRecord withFiller(byte[] value) {
        return copy(cardNumber, accountId, cvv, embossedName, expirationDate, activeStatus,
                FixedWidth.requireBytes(value, 59, "filler"));
    }
    private CardRecord copy(String pan, String acct, String code, String name, String expiry, String active, byte[] fill) {
        return new CardRecord(pan, acct, code, name, expiry, active, fill, original, charset);
    }
    @Override public String toString() { return "CardRecord[cardNumber=REDACTED, accountId=REDACTED, cvv=REDACTED, embossedName=REDACTED, expirationDate=REDACTED, activeStatus=REDACTED]"; }
}
