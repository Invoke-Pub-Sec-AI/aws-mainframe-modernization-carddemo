package com.amazonaws.carddemo.records.validation;

public record Violation(String field, int offset, String rule) { }
