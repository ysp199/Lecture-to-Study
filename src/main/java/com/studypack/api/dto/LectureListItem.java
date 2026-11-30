package com.studypack.api.dto;

import java.time.Instant;
import java.util.UUID;

public record LectureListItem(
        UUID id,
        String title,
        String sourceType,
        Integer durationSeconds,
        String status,
        int progressPct,
        UUID jobId,
        Instant createdAt
) {}
