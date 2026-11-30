package com.studypack.api.dto;

public record KeyTermDto(
        String term,
        String definition,
        long firstSeenTimestampSec,
        String importance
) {}
