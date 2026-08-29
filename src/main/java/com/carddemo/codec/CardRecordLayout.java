package com.carddemo.codec;

import com.carddemo.codec.provenance.FieldProvenance;
import java.util.List;

/** Byte layout derived from app/cpy/CVACT02Y.cpy; no charset is implied. */
public final class CardRecordLayout {
    public static final int LENGTH = 150;
    public static final List<FieldProvenance> FIELDS = List.of(
            field("cardNumber", "CARD-NUM", 0, 16, 5),
            field("accountId", "CARD-ACCT-ID", 16, 27, 6),
            field("cvvCode", "CARD-CVV-CD", 27, 30, 7),
            field("embossedName", "CARD-EMBOSSED-NAME", 30, 80, 8),
            field("expiryDate", "CARD-EXPIRAION-DATE", 80, 90, 9),
            field("activeStatus", "CARD-ACTIVE-STATUS", 90, 91, 10),
            field("filler", "FILLER", 91, 150, 11));

    private CardRecordLayout() { }

    private static FieldProvenance field(String javaField, String legacyField, int start, int end, int line) {
        return new FieldProvenance("card", javaField, legacyField, start, end, "app/cpy/CVACT02Y.cpy", line);
    }
}
