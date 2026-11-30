package com.studypack.api.dto;

import java.util.List;

public record QuizDto(
        List<QuizQuestionDto> questions
) {}
