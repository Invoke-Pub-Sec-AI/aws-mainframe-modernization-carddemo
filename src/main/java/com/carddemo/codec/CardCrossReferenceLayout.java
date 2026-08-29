package com.carddemo.codec;

import com.carddemo.codec.provenance.FieldProvenance;
import java.util.List;

/** Byte layout derived from app/cpy/CVACT03Y.cpy; no charset is implied. */
public final class CardCrossReferenceLayout {
    public static final int LENGTH = 50;
    public static final List<FieldProvenance> FIELDS = List.of(
            field("cardNumber", "XREF-CARD-NUM", 0, 16, 5),
            field("customerId", "XREF-CUST-ID", 16, 25, 6),
            field("accountId", "XREF-ACCT-ID", 25, 36, 7),
            field("filler", "FILLER", 36, 50, 8));

    private CardCrossReferenceLayout() { }

    private static FieldProvenance field(String javaField, String legacyField, int start, int end, int line) {
        return new FieldProvenance("xref", javaField, legacyField, start, end, "app/cpy/CVACT03Y.cpy", line);
    }
}
