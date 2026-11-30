package com.studypack.api.dto;

public record QuizAnswerFeedback(
        int questionIndex,
        boolean correct,
        int selectedIndex,
        int correctIndex,
        String explanation
) {}
