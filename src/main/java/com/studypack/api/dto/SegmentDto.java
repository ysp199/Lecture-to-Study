package com.studypack.api.dto;

public record SegmentDto(
        int index,
        long startMs,
        long endMs,
        String text
) {}
