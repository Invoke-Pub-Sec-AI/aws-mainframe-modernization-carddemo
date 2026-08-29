package com.amazonaws.carddemo.records.model;

import com.amazonaws.carddemo.records.codec.RecordFormatException;
import com.amazonaws.carddemo.records.layout.XrefLayout;

public final class XrefRecord extends RawRecord {
    private XrefRecord(byte[] image) { super(image); }
    public static XrefRecord parse(byte[] image) {
        if (image == null || image.length != XrefLayout.LENGTH) throw new RecordFormatException("xref", XrefLayout.LENGTH, image == null ? null : image.length);
        return new XrefRecord(image);
    }
    public String cardNumberAscii() { return ascii(XrefLayout.CARD_NUMBER); }
    public String customerIdAscii() { return ascii(XrefLayout.CUSTOMER_ID); }
    public String accountIdAscii() { return ascii(XrefLayout.ACCOUNT_ID); }
}
