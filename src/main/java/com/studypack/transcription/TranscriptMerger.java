package com.studypack.transcription;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class TranscriptMerger {

    public record ChunkTranscript(double offsetSec, List<RawSegment> segments) {}

    public record RawSegment(long startMs, long endMs, String text) {}

    public record MergedSegment(int index, long startMs, long endMs, String text) {}

    public List<MergedSegment> merge(List<ChunkTranscript> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return List.of();
        }

        List<MergedSegment> merged = new ArrayList<>();
        int nextIndex = 0;

        for (ChunkTranscript chunk : chunks) {
            if (chunk.segments() == null || chunk.segments().isEmpty()) {
                continue;
            }
            long offsetMs = Math.round(chunk.offsetSec() * 1000.0);

            for (RawSegment raw : chunk.segments()) {
                if (raw.text() == null || raw.text().isBlank()) {
                    continue;
                }
                long absStart = offsetMs + raw.startMs();
                long absEnd = offsetMs + raw.endMs();
                String trimmedText = raw.text().trim();

                if (!merged.isEmpty()) {
                    MergedSegment prev = merged.get(merged.size() - 1);
                    if (absStart < prev.endMs() && isOverlappingText(prev.text(), trimmedText)) {
                        String deduplicated = removeOverlapPrefix(prev.text(), trimmedText);
                        if (deduplicated.isBlank()) {
                            continue;
                        }
                        trimmedText = deduplicated;
                        absStart = Math.max(absStart, prev.endMs());
                        if (absEnd <= absStart) {
                            absEnd = absStart + 500;
                        }
                    }
                }

                merged.add(new MergedSegment(nextIndex++, absStart, absEnd, trimmedText));
            }
        }

        return merged;
    }

    private boolean isOverlappingText(String prevText, String currText) {
        String[] prevWords = prevText.toLowerCase().split("\\s+");
        String[] currWords = currText.toLowerCase().split("\\s+");
        if (prevWords.length == 0 || currWords.length == 0) {
            return false;
        }
        int maxCheck = Math.min(prevWords.length, Math.min(currWords.length, 8));
        for (int len = maxCheck; len >= 2; len--) {
            boolean match = true;
            for (int i = 0; i < len; i++) {
                String pw = prevWords[prevWords.length - len + i].replaceAll("[^a-z0-9]", "");
                String cw = currWords[i].replaceAll("[^a-z0-9]", "");
                if (!pw.equals(cw)) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return true;
            }
        }
        return prevText.trim().equalsIgnoreCase(currText.trim());
    }

    private String removeOverlapPrefix(String prevText, String currText) {
        if (prevText.trim().equalsIgnoreCase(currText.trim())) {
            return "";
        }
        String[] prevWords = prevText.split("\\s+");
        String[] currWords = currText.split("\\s+");
        int maxCheck = Math.min(prevWords.length, Math.min(currWords.length, 8));

        for (int len = maxCheck; len >= 2; len--) {
            boolean match = true;
            for (int i = 0; i < len; i++) {
                String pw = prevWords[prevWords.length - len + i].toLowerCase().replaceAll("[^a-z0-9]", "");
                String cw = currWords[i].toLowerCase().replaceAll("[^a-z0-9]", "");
                if (!pw.equals(cw)) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return String.join(" ", Arrays.copyOfRange(currWords, len, currWords.length)).trim();
            }
        }
        return currText;
    }
}
