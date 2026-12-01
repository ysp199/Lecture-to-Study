package com.studypack.generation;

import com.studypack.generation.schema.GeneratedKeyTerms;
import com.studypack.generation.schema.GeneratedSummary;
import com.studypack.model.TranscriptSegment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class KeyTermExtractor {

    private final StructuredOutputCaller outputCaller;
    private final OutputValidator validator;
    private final Resource keyTermsPromptResource;

    public KeyTermExtractor(
            StructuredOutputCaller outputCaller,
            OutputValidator validator,
            @Value("classpath:prompts/key-terms.st") Resource keyTermsPromptResource) {
        this.outputCaller = outputCaller;
        this.validator = validator;
        this.keyTermsPromptResource = keyTermsPromptResource;
    }

    public GeneratedKeyTerms extract(List<TranscriptSegment> segments, GeneratedSummary summary) {
        String content = buildContext(segments, summary);
        log.info("Extracting key terms from {} chars of context", content.length());
        return outputCaller.callWithRepair(
                keyTermsPromptResource,
                Map.of("content", content),
                GeneratedKeyTerms.class,
                validator::validate
        );
    }

    private String buildContext(List<TranscriptSegment> segments, GeneratedSummary summary) {
        StringBuilder sb = new StringBuilder();
        sb.append("SUMMARY:\n").append(summary.tldr()).append("\n\n");
        for (GeneratedSummary.SectionNote sec : summary.sections()) {
            sb.append(String.format("[%ds-%ds] %s: %s%n",
                    sec.startTimestampSec(), sec.endTimestampSec(), sec.heading(), sec.content()));
        }
        sb.append("\nTRANSCRIPT EXCERPTS:\n");
        String excerpts = segments.stream()
                .limit(120)
                .map(s -> String.format("[%ds] %s", s.getStartMs() / 1000, s.getText()))
                .collect(Collectors.joining("\n"));
        sb.append(excerpts);
        return sb.toString();
    }
}
