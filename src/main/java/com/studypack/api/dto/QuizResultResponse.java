package com.studypack.api.dto;

import java.util.List;
import java.util.UUID;

public record QuizResultResponse(
        UUID attemptId,
        int score,
        int total,
        List<QuizAnswerFeedback> feedback
) {}
