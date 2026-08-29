package com.amazonaws.carddemo.cardrecord.model;

import java.util.Arrays;
import java.util.Objects;

/** Immutable value corresponding to the 150-byte CVACT02Y record. */
public record CardRecord(
        String cardNumber,
        String accountId,
        String cvvCode,
        String embossedName,
        String expirationDateText,
        String activeStatus,
        byte[] filler) {

    public CardRecord {
        Objects.requireNonNull(cardNumber, "cardNumber");
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(cvvCode, "cvvCode");
        Objects.requireNonNull(embossedName, "embossedName");
        Objects.requireNonNull(expirationDateText, "expirationDateText");
        Objects.requireNonNull(activeStatus, "activeStatus");
        filler = Objects.requireNonNull(filler, "filler").clone();
    }

    @Override
    public byte[] filler() {
        return filler.clone();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CardRecord that)) return false;
        return cardNumber.equals(that.cardNumber)
                && accountId.equals(that.accountId)
                && cvvCode.equals(that.cvvCode)
                && embossedName.equals(that.embossedName)
                && expirationDateText.equals(that.expirationDateText)
                && activeStatus.equals(that.activeStatus)
                && Arrays.equals(filler, that.filler);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(cardNumber, accountId, cvvCode, embossedName, expirationDateText, activeStatus);
        return 31 * result + Arrays.hashCode(filler);
    }

    @Override
    public String toString() {
        return "CardRecord[fields=redacted, fillerLength=" + filler.length + "]";
    }
}
