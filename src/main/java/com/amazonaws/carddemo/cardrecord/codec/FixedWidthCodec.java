package com.amazonaws.carddemo.cardrecord.codec;

import java.nio.charset.Charset;

/** A deterministic codec for one canonical fixed-width record. */
public interface FixedWidthCodec<T> {
    int recordLength();

    T parse(byte[] record, Charset charset);

    byte[] serialize(T value, Charset charset);
}
