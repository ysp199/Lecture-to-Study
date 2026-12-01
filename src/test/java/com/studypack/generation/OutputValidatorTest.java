package com.studypack.generation;

import com.studypack.generation.schema.GeneratedKeyTerms;
import com.studypack.generation.schema.GeneratedQuiz;
import com.studypack.generation.schema.GeneratedSummary;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OutputValidatorTest {

    private final OutputValidator validator = new OutputValidator();

    @Test
    @DisplayName("Valid summary passes validation")
    void validSummaryPasses() {
        var summary = new GeneratedSummary(
                "Short overview.",
                List.of(new GeneratedSummary.SectionNote("Intro", "Details here.", 0, 120)),
                List.of("Key point 1")
        );
        assertTrue(validator.validate(summary).valid());
    }

    @Test
    @DisplayName("Summary with blank TL;DR fails validation")
    void blankTldrFails() {
        var summary = new GeneratedSummary(
                " ",
                List.of(new GeneratedSummary.SectionNote("Intro", "Details", 0, 120)),
                List.of("Key point 1")
        );
        assertFalse(validator.validate(summary).valid());
    }

    @Test
    @DisplayName("Quiz with out-of-range correctIndex fails validation")
    void outOfRangeQuizIndexFails() {
        var quiz = new GeneratedQuiz(List.of(
                new GeneratedQuiz.GeneratedQuestion(
                        "MCQ", "What is CAP?", List.of("A", "B", "C", "D"), 4, "Because...", 120, "MEDIUM")
        ));
        var result = validator.validate(quiz);
        assertFalse(result.valid());
        assertFalse(result.errors().isEmpty());
    }

    @Test
    @DisplayName("Valid key terms pass validation")
    void validKeyTermsPass() {
        var terms = new GeneratedKeyTerms(List.of(
                new GeneratedKeyTerms.GeneratedKeyTerm("CAP Theorem", "Consistency, Availability, Partition Tolerance", 45, "HIGH")
        ));
        assertTrue(validator.validate(terms).valid());
    }
}
