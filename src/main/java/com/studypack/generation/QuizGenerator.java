package com.studypack.generation;

import com.studypack.generation.schema.GeneratedKeyTerms;
import com.studypack.generation.schema.GeneratedQuiz;
import com.studypack.generation.schema.GeneratedSummary;
import com.studypack.model.TranscriptSegment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class QuizGenerator {

    private final StructuredOutputCaller outputCaller;
    private final OutputValidator validator;
    private final GenerationProperties properties;
    private final Resource quizPromptResource;

    public QuizGenerator(
            StructuredOutputCaller outputCaller,
            OutputValidator validator,
            GenerationProperties properties,
            @Value("classpath:prompts/quiz.st") Resource quizPromptResource) {
        this.outputCaller = outputCaller;
        this.validator = validator;
        this.properties = properties;
        this.quizPromptResource = quizPromptResource;
    }

    public GeneratedQuiz generate(
            List<TranscriptSegment> segments,
            GeneratedSummary summary,
            GeneratedKeyTerms keyTerms) {

        int batchSize = Math.max(1, properties.getQuizBatchSize());
        List<GeneratedQuiz.GeneratedQuestion> allQuestions = new ArrayList<>();

        List<GeneratedSummary.SectionNote> sections = summary.sections();
        int batchCount = Math.max(1, Math.min(3, (sections.size() + 1) / 2));

        for (int b = 0; b < batchCount; b++) {
            String context = buildBatchContext(segments, summary, keyTerms, b, batchCount);
            log.info("Generating quiz batch {}/{} ({} questions)", b + 1, batchCount, batchSize);
            GeneratedQuiz batch = outputCaller.callWithRepair(
                    quizPromptResource,
                    Map.of("count", batchSize, "content", context),
                    GeneratedQuiz.class,
                    validator::validate
            );
            allQuestions.addAll(batch.questions());
        }

        return new GeneratedQuiz(allQuestions);
    }

    private String buildBatchContext(
            List<TranscriptSegment> segments,
            GeneratedSummary summary,
            GeneratedKeyTerms keyTerms,
            int batchIndex,
            int totalBatches) {

        StringBuilder sb = new StringBuilder();
        sb.append("SUMMARY TL;DR: ").append(summary.tldr()).append("\n\n");

        List<GeneratedSummary.SectionNote> sections = summary.sections();
        int startIdx = (batchIndex * sections.size()) / totalBatches;
        int endIdx = Math.max(startIdx + 1, ((batchIndex + 1) * sections.size()) / totalBatches);
        for (int i = startIdx; i < Math.min(endIdx, sections.size()); i++) {
            var sec = sections.get(i);
            sb.append(String.format("Section [%ds-%ds] %s: %s%n",
                    sec.startTimestampSec(), sec.endTimestampSec(), sec.heading(), sec.content()));
        }

        if (keyTerms != null && keyTerms.terms() != null && !keyTerms.terms().isEmpty()) {
            sb.append("\nKEY TERMS:\n");
            sb.append(keyTerms.terms().stream()
                    .limit(10)
                    .map(t -> String.format("- %s [%ds]: %s", t.term(), t.firstSeenTimestampSec(), t.definition()))
                    .collect(Collectors.joining("\n")));
        }

        if (!segments.isEmpty()) {
            int segStart = (batchIndex * segments.size()) / totalBatches;
            int segEnd = Math.min(segments.size(), segStart + 40);
            sb.append("\nTRANSCRIPT EXCERPT:\n");
            for (int i = segStart; i < segEnd; i++) {
                var s = segments.get(i);
                sb.append(String.format("[%ds] %s%n", s.getStartMs() / 1000, s.getText()));
            }
        }

        return sb.toString();
    }
}
