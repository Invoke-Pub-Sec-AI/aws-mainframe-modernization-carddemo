package io.carddemo.records.card;

import io.carddemo.records.codec.FixedWidth;
import io.carddemo.records.codec.SupportedCharsets;
import io.carddemo.records.codec.ValidationFinding;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

public final class CardRecordCodec {
    public static final int RECORD_LENGTH = 150;
    public CardRecord parse(byte[] input, Charset requested) {
        Charset cs = SupportedCharsets.require(requested); byte[] b = FixedWidth.requireRecord(input, RECORD_LENGTH);
        return new CardRecord(FixedWidth.decode(b,0,16,cs,"cardNumber"), FixedWidth.decode(b,16,27,cs,"accountId"),
                FixedWidth.decode(b,27,30,cs,"cvv"), FixedWidth.decode(b,30,80,cs,"embossedName"),
                FixedWidth.decode(b,80,90,cs,"expirationDate"), FixedWidth.decode(b,90,91,cs,"activeStatus"),
                FixedWidth.slice(b,91,150), b, cs);
    }
    public List<ValidationFinding> validate(CardRecord record) {
        List<ValidationFinding> out = new ArrayList<>();
        digits(record.accountId(), "accountId", 16, 27, out); digits(record.cvv(), "cvv", 27, 30, out);
        return List.copyOf(out);
    }
    private static void digits(String value, String field, int start, int end, List<ValidationFinding> out) {
        if (!value.chars().allMatch(c -> c >= '0' && c <= '9'))
            out.add(new ValidationFinding(ValidationFinding.Severity.ERROR, field, start, end, "non-display-digit PIC 9"));
    }
    public byte[] serialize(CardRecord record) {
        Charset cs = SupportedCharsets.require(record.charset()); CardRecord decoded = parse(record.original(), cs);
        if (record.unchangedFrom(decoded)) return record.original();
        byte[] out = new byte[RECORD_LENGTH]; int p = 0;
        p = put(out,p,FixedWidth.encode(record.cardNumber(),16,cs,"cardNumber"));
        p = put(out,p,FixedWidth.encode(record.accountId(),11,cs,"accountId"));
        p = put(out,p,FixedWidth.encode(record.cvv(),3,cs,"cvv"));
        p = put(out,p,FixedWidth.encode(record.embossedName(),50,cs,"embossedName"));
        p = put(out,p,FixedWidth.encode(record.expirationDate(),10,cs,"expirationDate"));
        p = put(out,p,FixedWidth.encode(record.activeStatus(),1,cs,"activeStatus"));
        put(out,p,record.filler()); return out;
    }
    private static int put(byte[] target, int offset, byte[] value) { System.arraycopy(value,0,target,offset,value.length); return offset+value.length; }
}
