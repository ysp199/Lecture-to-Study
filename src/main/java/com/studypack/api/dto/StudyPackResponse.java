package com.studypack.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StudyPackResponse(
        UUID id,
        UUID lectureId,
        SummaryDto summary,
        List<KeyTermDto> keyTerms,
        QuizDto quiz,
        String modelName,
        String promptVersion,
        Instant createdAt
) {}
