package com.studypack.api.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record QuizSubmissionRequest(
        @NotNull List<Integer> answers
) {}
