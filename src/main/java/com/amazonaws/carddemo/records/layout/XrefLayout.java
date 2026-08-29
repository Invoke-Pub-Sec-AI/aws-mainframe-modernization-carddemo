package com.amazonaws.carddemo.records.layout;

public final class XrefLayout {
    public static final int LENGTH = 50;
    public static final Field CARD_NUMBER = new Field("cardNumber", 0, 16);
    public static final Field CUSTOMER_ID = new Field("customerId", 16, 9);
    public static final Field ACCOUNT_ID = new Field("accountId", 25, 11);
    public static final Field FILLER = new Field("filler", 36, 14);
    private XrefLayout() { }
}
