package com.studypack.api.dto;

import java.time.Instant;
import java.util.UUID;

public record LectureDetailResponse(
        UUID id,
        String title,
        String sourceType,
        String sourceUrl,
        Integer durationSeconds,
        String language,
        boolean hasStudyPack,
        UUID jobId,
        String jobState,
        Instant createdAt
) {}
