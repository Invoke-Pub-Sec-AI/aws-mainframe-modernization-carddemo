package com.amazonaws.carddemo.records.layout;

public final class CardLayout {
    public static final int LENGTH = 150;
    public static final Field CARD_NUMBER = new Field("cardNumber", 0, 16);
    public static final Field ACCOUNT_ID = new Field("accountId", 16, 11);
    public static final Field CVV = new Field("cvv", 27, 3);
    public static final Field EMBOSSED_NAME = new Field("embossedName", 30, 50);
    public static final Field EXPIRATION_DATE = new Field("expirationDate", 80, 10);
    public static final Field ACTIVE_STATUS = new Field("activeStatus", 90, 1);
    public static final Field FILLER = new Field("filler", 91, 59);
    private CardLayout() { }
}
