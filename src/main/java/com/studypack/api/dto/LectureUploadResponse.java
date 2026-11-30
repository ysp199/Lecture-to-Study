package com.studypack.api.dto;

import java.util.UUID;

public record LectureUploadResponse(
        UUID lectureId,
        UUID jobId,
        String message
) {}
