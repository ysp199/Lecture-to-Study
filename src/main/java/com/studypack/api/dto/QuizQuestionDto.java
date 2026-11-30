package com.studypack.api.dto;

import java.util.List;

public record QuizQuestionDto(
        String type,
        String question,
        List<String> options,
        int correctIndex,
        String explanation,
        long sourceTimestampSec,
        String difficulty
) {}
