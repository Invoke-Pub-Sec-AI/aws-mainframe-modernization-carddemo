package com.amazonaws.carddemo.cardrecord.codec;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.util.Arrays;
import java.util.Objects;

final class CodecSupport {
    private static final int RADIX = 10;
    private CodecSupport() {}

    static byte[] digitBytes(Charset charset) {
        Objects.requireNonNull(charset, "charset must be explicit");
        CharsetEncoder encoder = strictEncoder(charset);
        CharsetDecoder decoder = strictDecoder(charset);
        if (encoder.maxBytesPerChar() > 1.0f || decoder.maxCharsPerByte() > 1.0f) {
            throw new IllegalArgumentException("charset category: variable-width or multi-byte encoding is unsupported");
        }
        byte[] digits = new byte[10];
        for (int i = 0; i < digits.length; i++) {
            byte[] encoded = encode(Character.toString((char) ('0' + i)), charset, "charset-digits", 1);
            digits[i] = encoded[0];
        }
        if (Arrays.stream(toUnsigned(digits)).distinct().count() != RADIX) {
            throw new IllegalArgumentException("charset category: digit encoding is not distinct");
        }
        return digits;
    }

    static String decode(byte[] source, int offset, int length, Charset charset, String field) {
        try {
            String decoded = strictDecoder(charset).decode(ByteBuffer.wrap(source, offset, length)).toString();
            byte[] reencoded = encode(decoded, charset, field, length);
            byte[] original = Arrays.copyOfRange(source, offset, offset + length);
            if (!Arrays.equals(original, reencoded)) {
                throw invalid(field, "bytes are not reversible in the selected charset", null);
            }
            return decoded;
        } catch (CharacterCodingException exception) {
            throw invalid(field, "bytes cannot be decoded", exception);
        }
    }

    static byte[] encode(String value, Charset charset, String field, int expectedLength) {
        try {
            ByteBuffer encoded = strictEncoder(charset).encode(CharBuffer.wrap(value));
            byte[] bytes = new byte[encoded.remaining()];
            encoded.get(bytes);
            if (bytes.length != expectedLength) {
                throw invalid(field, "encoded width must be " + expectedLength + " bytes", null);
            }
            return bytes;
        } catch (CharacterCodingException exception) {
            throw invalid(field, "text cannot be encoded", exception);
        }
    }

    static void requireDigits(byte[] record, int offset, int length, byte[] digits, String field) {
        for (int index = offset; index < offset + length; index++) {
            boolean digit = false;
            for (byte expected : digits) {
                digit |= record[index] == expected;
            }
            if (!digit) {
                throw invalid(field, "PIC 9 validation failed", null);
            }
        }
    }

    static void copy(byte[] target, int offset, byte[] field) {
        System.arraycopy(field, 0, target, offset, field.length);
    }

    static IllegalArgumentException invalid(String field, String category, Throwable cause) {
        return new IllegalArgumentException("invalid fixed-width record field '" + field + "': " + category, cause);
    }

    private static CharsetEncoder strictEncoder(Charset charset) {
        return charset.newEncoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
    }

    private static CharsetDecoder strictDecoder(Charset charset) {
        return charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
    }

    private static int[] toUnsigned(byte[] values) {
        int[] result = new int[values.length];
        for (int i = 0; i < values.length; i++) result[i] = Byte.toUnsignedInt(values[i]);
        return result;
    }
}
