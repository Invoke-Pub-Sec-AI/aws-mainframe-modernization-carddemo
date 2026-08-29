package com.amazonaws.carddemo.records.model;

import com.amazonaws.carddemo.records.codec.RecordFormatException;
import com.amazonaws.carddemo.records.layout.CardLayout;

public final class CardRecord extends RawRecord {
    private CardRecord(byte[] image) { super(image); }
    public static CardRecord parse(byte[] image) {
        if (image == null || image.length != CardLayout.LENGTH) throw new RecordFormatException("card", CardLayout.LENGTH, image == null ? null : image.length);
        return new CardRecord(image);
    }
    public String cardNumberAscii() { return ascii(CardLayout.CARD_NUMBER); }
    public String accountIdAscii() { return ascii(CardLayout.ACCOUNT_ID); }
    public String cvvAscii() { return ascii(CardLayout.CVV); }
    public String embossedNameAscii() { return ascii(CardLayout.EMBOSSED_NAME); }
    public String expirationDateAscii() { return ascii(CardLayout.EXPIRATION_DATE); }
    public String activeStatusAscii() { return ascii(CardLayout.ACTIVE_STATUS); }
}
