package com.carddemo.codec.validation;

import com.carddemo.codec.CardCrossReferenceLayout;
import com.carddemo.codec.CardCrossReferenceRecord;
import com.carddemo.codec.CardRecord;
import com.carddemo.codec.CardRecordLayout;
import com.carddemo.codec.FixedWidthRecord;
import com.carddemo.codec.provenance.FieldProvenance;
import java.util.ArrayList;
import java.util.List;

/** Explicit, optional ASCII digit policy for legacy PIC 9 byte ranges. */
public final class CardRecordValidator {
    private CardRecordValidator() { }
    public static List<ValidationError> validate(CardRecord record, ValidationProfile profile) {
        return validate(record, CardRecordLayout.FIELDS, profile, List.of("accountId", "cvvCode"));
    }
    public static List<ValidationError> validate(CardCrossReferenceRecord record, ValidationProfile profile) {
        return validate(record, CardCrossReferenceLayout.FIELDS, profile, List.of("customerId", "accountId"));
    }
    private static List<ValidationError> validate(FixedWidthRecord record, List<FieldProvenance> fields,
                                                   ValidationProfile profile, List<String> digitFields) {
        if (record == null || profile == null) {
            throw new IllegalArgumentException("Record and profile must not be null");
        }
        if (profile == ValidationProfile.NONE) {
            return List.of();
        }
        List<ValidationError> errors = new ArrayList<>();
        for (FieldProvenance field : fields) {
            if (digitFields.contains(field.javaField()) && !asciiDigits(record.fieldBytes(field.javaField()))) {
                errors.add(new ValidationError(field.recordKind(), field.javaField(), field.startInclusive(),
                        field.endExclusive(), "ASCII_PIC_9", field.recordKind() + ":" + field.legacyField()));
            }
        }
        return List.copyOf(errors);
    }
    private static boolean asciiDigits(byte[] bytes) {
        for (byte value : bytes) {
            if (value < '0' || value > '9') {
                return false;
            }
        }
        return true;
    }
}
