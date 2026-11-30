package com.studypack.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record JobStatusResponse(
        UUID jobId,
        UUID lectureId,
        String state,
        String currentStep,
        int progressPct,
        String errorCode,
        String errorMessage,
        Instant startedAt,
        Instant finishedAt,
        List<JobStepDetail> steps
) {}
