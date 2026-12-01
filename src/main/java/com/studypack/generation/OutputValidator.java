package com.studypack.generation;

import com.studypack.generation.schema.GeneratedKeyTerms;
import com.studypack.generation.schema.GeneratedQuiz;
import com.studypack.generation.schema.GeneratedSummary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class OutputValidator {

    public record ValidationResult(boolean valid, List<String> errors) {}

    public ValidationResult validate(GeneratedSummary summary) {
        List<String> errors = new ArrayList<>();
        if (summary == null) {
            errors.add("Summary must not be null");
            return new ValidationResult(false, errors);
        }
        if (summary.tldr() == null || summary.tldr().isBlank()) {
            errors.add("Summary TL;DR must not be blank");
        }
        if (summary.sections() == null || summary.sections().isEmpty()) {
            errors.add("Summary must contain at least one section");
        } else {
            for (int i = 0; i < summary.sections().size(); i++) {
                var sec = summary.sections().get(i);
                if (sec.heading() == null || sec.heading().isBlank()) {
                    errors.add("Section " + i + " heading must not be blank");
                }
                if (sec.content() == null || sec.content().isBlank()) {
                    errors.add("Section " + i + " content must not be blank");
                }
            }
        }
        if (summary.keyTakeaways() == null || summary.keyTakeaways().isEmpty()) {
            errors.add("Summary must contain at least one key takeaway");
        }
        return new ValidationResult(errors.isEmpty(), errors);
    }

    public ValidationResult validate(GeneratedKeyTerms keyTerms) {
        List<String> errors = new ArrayList<>();
        if (keyTerms == null || keyTerms.terms() == null || keyTerms.terms().isEmpty()) {
            errors.add("Key terms list must not be empty");
            return new ValidationResult(false, errors);
        }
        for (int i = 0; i < keyTerms.terms().size(); i++) {
            var term = keyTerms.terms().get(i);
            if (term.term() == null || term.term().isBlank()) {
                errors.add("Term " + i + " name must not be blank");
            }
            if (term.definition() == null || term.definition().isBlank()) {
                errors.add("Term " + i + " definition must not be blank");
            }
        }
        return new ValidationResult(errors.isEmpty(), errors);
    }

    public ValidationResult validate(GeneratedQuiz quiz) {
        List<String> errors = new ArrayList<>();
        if (quiz == null || quiz.questions() == null || quiz.questions().isEmpty()) {
            errors.add("Quiz must contain at least one question");
            return new ValidationResult(false, errors);
        }
        for (int i = 0; i < quiz.questions().size(); i++) {
            var q = quiz.questions().get(i);
            if (q.question() == null || q.question().isBlank()) {
                errors.add("Question " + i + " text must not be blank");
            }
            if (q.options() == null || q.options().isEmpty()) {
                errors.add("Question " + i + " must have options");
            } else {
                if ("MCQ".equalsIgnoreCase(q.type()) && q.options().size() != 4) {
                    errors.add("Question " + i + " is MCQ and must have exactly 4 options, but has " + q.options().size());
                }
                if ("TRUE_FALSE".equalsIgnoreCase(q.type()) && q.options().size() != 2) {
                    errors.add("Question " + i + " is TRUE_FALSE and must have exactly 2 options, but has " + q.options().size());
                }
                if (q.correctIndex() < 0 || q.correctIndex() >= q.options().size()) {
                    errors.add("Question " + i + " correctIndex " + q.correctIndex()
                            + " is invalid for " + q.options().size() + " options; use the zero-based array position from 0 to "
                            + (q.options().size() - 1));
                }
            }
            if (q.explanation() == null || q.explanation().isBlank()) {
                errors.add("Question " + i + " must have an explanation");
            }
        }
        return new ValidationResult(errors.isEmpty(), errors);
    }
}
