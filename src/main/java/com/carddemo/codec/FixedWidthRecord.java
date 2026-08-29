package com.carddemo.codec;

/** Immutable lossless fixed-width record whose bytes are canonical. */
public interface FixedWidthRecord {
    byte[] rawBytes();

    byte[] fieldBytes(String javaField);
}
