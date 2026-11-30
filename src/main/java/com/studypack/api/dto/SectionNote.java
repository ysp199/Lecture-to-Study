package com.studypack.api.dto;

public record SectionNote(
        String heading,
        String content,
        long startTimestampSec,
        long endTimestampSec
) {}
