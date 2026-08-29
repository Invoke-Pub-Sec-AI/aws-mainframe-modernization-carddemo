package com.amazonaws.carddemo.cardrecord.model;

import java.util.Arrays;
import java.util.Objects;

/** Immutable value corresponding to the 50-byte CVACT03Y record. */
public record CardCrossReferenceRecord(
        String cardNumber,
        String customerId,
        String accountId,
        byte[] filler) {

    public CardCrossReferenceRecord {
        Objects.requireNonNull(cardNumber, "cardNumber");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(accountId, "accountId");
        filler = Objects.requireNonNull(filler, "filler").clone();
    }

    @Override
    public byte[] filler() {
        return filler.clone();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CardCrossReferenceRecord that)) return false;
        return cardNumber.equals(that.cardNumber)
                && customerId.equals(that.customerId)
                && accountId.equals(that.accountId)
                && Arrays.equals(filler, that.filler);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(cardNumber, customerId, accountId);
        return 31 * result + Arrays.hashCode(filler);
    }

    @Override
    public String toString() {
        return "CardCrossReferenceRecord[fields=redacted, fillerLength=" + filler.length + "]";
    }
}
