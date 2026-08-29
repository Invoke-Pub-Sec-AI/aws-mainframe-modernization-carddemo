package com.amazonaws.carddemo.records.validation;

import com.amazonaws.carddemo.records.layout.CardLayout;
import com.amazonaws.carddemo.records.layout.Field;
import com.amazonaws.carddemo.records.layout.XrefLayout;
import com.amazonaws.carddemo.records.model.CardRecord;
import com.amazonaws.carddemo.records.model.XrefRecord;
import java.util.ArrayList;
import java.util.List;

/** Checks named display fields before bytes are emitted under the explicit ASCII profile. */
public final class AsciiProfileValidator {
    private AsciiProfileValidator() { }

    public static List<Violation> validate(CardRecord record) {
        byte[] image = record.serialize();
        var result = new ArrayList<Violation>();
        check(image, CardLayout.CARD_NUMBER, result);
        check(image, CardLayout.ACCOUNT_ID, result);
        check(image, CardLayout.CVV, result);
        check(image, CardLayout.EMBOSSED_NAME, result);
        check(image, CardLayout.EXPIRATION_DATE, result);
        check(image, CardLayout.ACTIVE_STATUS, result);
        return List.copyOf(result);
    }

    public static List<Violation> validate(XrefRecord record) {
        byte[] image = record.serialize();
        var result = new ArrayList<Violation>();
        check(image, XrefLayout.CARD_NUMBER, result);
        check(image, XrefLayout.CUSTOMER_ID, result);
        check(image, XrefLayout.ACCOUNT_ID, result);
        return List.copyOf(result);
    }

    private static void check(byte[] image, Field field, List<Violation> result) {
        int end = field.offset() + field.length();
        for (int index = field.offset(); index < end; index++) {
            if ((image[index] & 0x80) != 0) {
                result.add(new Violation(field.name(), field.offset(), "US_ASCII"));
                return;
            }
        }
    }
}
