package io.carddemo.records.codec;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Explicit allow-list for the fixed-width external contracts. */
public final class SupportedCharsets {
    private SupportedCharsets() { }

    public static Charset ascii() { return StandardCharsets.US_ASCII; }

    public static Charset ibm1047() {
        if (!Charset.isSupported("IBM1047")) {
            throw new CodecException(CodecException.Category.CHARSET, "IBM1047 is unavailable in this runtime");
        }
        return Charset.forName("IBM1047");
    }

    public static Charset named(String name) {
        if (name == null) throw new CodecException(CodecException.Category.CHARSET, "charset is required");
        String normalized = name.toUpperCase(Locale.ROOT);
        if (normalized.equals("US-ASCII") || normalized.equals("ASCII")) return ascii();
        if (normalized.equals("IBM1047") || normalized.equals("CP1047")) return ibm1047();
        throw new CodecException(CodecException.Category.CHARSET, "unsupported charset");
    }

    public static Charset require(Charset charset) {
        if (charset == null) throw new CodecException(CodecException.Category.CHARSET, "charset is required");
        if (charset.equals(ascii())) return ascii();
        if (charset.equals(ibm1047())) return ibm1047();
        throw new CodecException(CodecException.Category.CHARSET, "unsupported charset");
    }
}
