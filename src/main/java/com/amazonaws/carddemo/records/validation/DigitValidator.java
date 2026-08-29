package com.amazonaws.carddemo.records.validation;

import com.amazonaws.carddemo.records.layout.CardLayout;
import com.amazonaws.carddemo.records.layout.Field;
import com.amazonaws.carddemo.records.layout.XrefLayout;
import com.amazonaws.carddemo.records.model.CardRecord;
import com.amazonaws.carddemo.records.model.XrefRecord;
import java.util.ArrayList;
import java.util.List;

public final class DigitValidator {
    private DigitValidator() { }
    public static List<Violation> validate(CardRecord record) {
        var result = new ArrayList<Violation>();
        check(record.accountIdAscii(), CardLayout.ACCOUNT_ID, result);
        check(record.cvvAscii(), CardLayout.CVV, result);
        return List.copyOf(result);
    }
    public static List<Violation> validate(XrefRecord record) {
        var result = new ArrayList<Violation>();
        check(record.customerIdAscii(), XrefLayout.CUSTOMER_ID, result);
        check(record.accountIdAscii(), XrefLayout.ACCOUNT_ID, result);
        return List.copyOf(result);
    }
    private static void check(String value, Field field, List<Violation> result) {
        for (int i = 0; i < value.length(); i++) if (value.charAt(i) < '0' || value.charAt(i) > '9') {
            result.add(new Violation(field.name(), field.offset(), "ASCII_DIGITS")); return;
        }
    }
}
