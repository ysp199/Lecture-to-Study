package com.studypack.generation;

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
public class SummaryGenerator {

    private final StructuredOutputCaller outputCaller;
    private final OutputValidator validator;
    private final GenerationProperties properties;
    private final Resource mapPromptResource;
    private final Resource reducePromptResource;

    public SummaryGenerator(
            StructuredOutputCaller outputCaller,
            OutputValidator validator,
            GenerationProperties properties,
            @Value("classpath:prompts/summary-map.st") Resource mapPromptResource,
            @Value("classpath:prompts/summary-reduce.st") Resource reducePromptResource) {
        this.outputCaller = outputCaller;
        this.validator = validator;
        this.properties = properties;
        this.mapPromptResource = mapPromptResource;
        this.reducePromptResource = reducePromptResource;
    }

    public GeneratedSummary generateSummary(List<TranscriptSegment> segments) {
        if (segments == null || segments.isEmpty()) {
            throw new IllegalArgumentException("Cannot summarize an empty transcript");
        }

        List<List<TranscriptSegment>> windows = splitIntoWindows(segments, properties.getMapWindowMinutes());
        log.info("Summarizing {} transcript segments across {} map windows", segments.size(), windows.size());

        if (windows.size() == 1) {
            String transcriptText = formatWindow(windows.get(0));
            return outputCaller.callWithRepair(
                    mapPromptResource,
                    Map.of("transcript", transcriptText),
                    GeneratedSummary.class,
                    validator::validate
            );
        }

        List<GeneratedSummary> mapSummaries = new ArrayList<>();
        for (int i = 0; i < windows.size(); i++) {
            String windowText = formatWindow(windows.get(i));
            log.debug("Running map summary for window {}/{}", i + 1, windows.size());
            GeneratedSummary windowSummary = outputCaller.callWithRepair(
                    mapPromptResource,
                    Map.of("transcript", windowText),
                    GeneratedSummary.class,
                    validator::validate
            );
            mapSummaries.add(windowSummary);
        }

        String combinedSections = mapSummaries.stream()
                .map(this::formatMapSummaryForReduce)
                .collect(Collectors.joining("\n\n---\n\n"));

        return outputCaller.callWithRepair(
                reducePromptResource,
                Map.of("sections", combinedSections),
                GeneratedSummary.class,
                validator::validate
        );
    }

    private List<List<TranscriptSegment>> splitIntoWindows(List<TranscriptSegment> segments, int windowMinutes) {
        long windowMs = Math.max(1, windowMinutes) * 60_000L;
        List<List<TranscriptSegment>> windows = new ArrayList<>();
        List<TranscriptSegment> current = new ArrayList<>();
        long windowStartMs = segments.get(0).getStartMs();

        for (TranscriptSegment seg : segments) {
            if (!current.isEmpty() && (seg.getStartMs() - windowStartMs) >= windowMs) {
                windows.add(current);
                current = new ArrayList<>();
                windowStartMs = seg.getStartMs();
            }
            current.add(seg);
        }
        if (!current.isEmpty()) {
            windows.add(current);
        }
        return windows;
    }

    private String formatWindow(List<TranscriptSegment> window) {
        return window.stream()
                .map(s -> String.format("[%ds-%ds] %s", s.getStartMs() / 1000, s.getEndMs() / 1000, s.getText()))
                .collect(Collectors.joining("\n"));
    }

    private String formatMapSummaryForReduce(GeneratedSummary summary) {
        StringBuilder sb = new StringBuilder();
        sb.append("Overview: ").append(summary.tldr()).append('\n');
        for (GeneratedSummary.SectionNote sec : summary.sections()) {
            sb.append(String.format("- %s [%ds-%ds]: %s%n",
                    sec.heading(), sec.startTimestampSec(), sec.endTimestampSec(), sec.content()));
        }
        return sb.toString();
    }
}
