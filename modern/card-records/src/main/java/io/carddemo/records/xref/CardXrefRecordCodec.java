package io.carddemo.records.xref;

import io.carddemo.records.codec.FixedWidth; import io.carddemo.records.codec.SupportedCharsets; import io.carddemo.records.codec.ValidationFinding;
import java.nio.charset.Charset; import java.util.ArrayList; import java.util.List;

public final class CardXrefRecordCodec {
    public static final int RECORD_LENGTH=50;
    public CardXrefRecord parse(byte[] input, Charset requested){Charset cs=SupportedCharsets.require(requested); byte[] b=FixedWidth.requireRecord(input,RECORD_LENGTH);
        return new CardXrefRecord(FixedWidth.decode(b,0,16,cs,"cardNumber"),FixedWidth.decode(b,16,25,cs,"customerId"),FixedWidth.decode(b,25,36,cs,"accountId"),FixedWidth.slice(b,36,50),b,cs);}
    public List<ValidationFinding> validate(CardXrefRecord r){List<ValidationFinding> out=new ArrayList<>(); digits(r.customerId(),"customerId",16,25,out);digits(r.accountId(),"accountId",25,36,out);return List.copyOf(out);}
    private static void digits(String v,String f,int s,int e,List<ValidationFinding> out){if(!v.chars().allMatch(c->c>='0'&&c<='9'))out.add(new ValidationFinding(ValidationFinding.Severity.ERROR,f,s,e,"non-display-digit PIC 9"));}
    public byte[] serialize(CardXrefRecord r){Charset cs=SupportedCharsets.require(r.charset());CardXrefRecord d=parse(r.original(),cs);if(r.unchangedFrom(d))return r.original();byte[] out=new byte[RECORD_LENGTH];int p=0;
        p=put(out,p,FixedWidth.encode(r.cardNumber(),16,cs,"cardNumber"));p=put(out,p,FixedWidth.encode(r.customerId(),9,cs,"customerId"));p=put(out,p,FixedWidth.encode(r.accountId(),11,cs,"accountId"));put(out,p,r.filler());return out;}
    private static int put(byte[] t,int o,byte[] v){System.arraycopy(v,0,t,o,v.length);return o+v.length;}
}
