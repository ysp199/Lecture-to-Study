package com.studypack.api.dto;

import java.time.Instant;

public record JobStepDetail(
        String stepName,
        String status,
        int attempt,
        Instant startedAt,
        Instant finishedAt
) {}
