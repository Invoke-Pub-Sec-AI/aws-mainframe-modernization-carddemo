package io.carddemo.records.codec;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.Arrays;

public final class FixedWidth {
    private FixedWidth() { }

    public static byte[] requireRecord(byte[] bytes, int length) {
        if (bytes == null) throw new CodecException(CodecException.Category.LENGTH, "record bytes are required");
        if (bytes.length != length) throw new CodecException(CodecException.Category.LENGTH, "record has wrong byte length");
        return bytes.clone();
    }

    public static byte[] requireBytes(byte[] bytes, int length, String field) {
        if (bytes == null) throw new CodecException(CodecException.Category.LENGTH, field + " bytes are required");
        if (bytes.length != length) {
            throw new CodecException(CodecException.Category.LENGTH, field + " has wrong byte length");
        }
        return bytes.clone();
    }

    public static String decode(byte[] bytes, int start, int end, Charset charset, String field) {
        try {
            return charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes, start, end - start)).toString();
        } catch (CharacterCodingException e) {
            throw new CodecException(CodecException.Category.ENCODING, field + " cannot be decoded", e);
        }
    }

    public static byte[] encode(String value, int width, Charset charset, String field) {
        if (value == null) throw new CodecException(CodecException.Category.ENCODING, field + " is required");
        try {
            ByteBuffer encoded = charset.newEncoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).encode(CharBuffer.wrap(value));
            if (encoded.remaining() != width) {
                throw new CodecException(CodecException.Category.LENGTH, field + " has wrong encoded byte length");
            }
            byte[] result = new byte[width];
            encoded.get(result);
            return result;
        } catch (CharacterCodingException e) {
            throw new CodecException(CodecException.Category.ENCODING, field + " cannot be encoded", e);
        }
    }

    public static byte[] slice(byte[] bytes, int start, int end) { return Arrays.copyOfRange(bytes, start, end); }
}
