package com.studypack.generation.schema;

import java.util.List;

public record GeneratedQuiz(
        List<GeneratedQuestion> questions
) {
    public record GeneratedQuestion(
            String type,
            String question,
            List<String> options,
            int correctIndex,
            String explanation,
            long sourceTimestampSec,
            String difficulty
    ) {}
}
