package com.carddemo.codec.validation;

/** Value-free validation outcome with field and source-provenance identifiers. */
public record ValidationError(String recordKind, String field, int startInclusive, int endExclusive,
                              String ruleId, String provenanceId) { }
