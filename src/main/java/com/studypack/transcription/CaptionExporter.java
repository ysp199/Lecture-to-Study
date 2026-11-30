package com.studypack.transcription;

import com.studypack.model.TranscriptSegment;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CaptionExporter {

    public String toSrt(List<TranscriptSegment> segments) {
        if (segments == null || segments.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments.size(); i++) {
            TranscriptSegment seg = segments.get(i);
            sb.append(i + 1).append('\n');
            sb.append(formatTimestamp(seg.getStartMs(), ','))
              .append(" --> ")
              .append(formatTimestamp(seg.getEndMs(), ','))
              .append('\n');
            sb.append(seg.getText().trim()).append("\n\n");
        }
        return sb.toString();
    }

    public String toVtt(List<TranscriptSegment> segments) {
        StringBuilder sb = new StringBuilder("WEBVTT\n\n");
        if (segments == null || segments.isEmpty()) {
            return sb.toString();
        }
        for (TranscriptSegment seg : segments) {
            sb.append(formatTimestamp(seg.getStartMs(), '.'))
              .append(" --> ")
              .append(formatTimestamp(seg.getEndMs(), '.'))
              .append('\n');
            sb.append(seg.getText().trim()).append("\n\n");
        }
        return sb.toString();
    }

    private String formatTimestamp(long totalMs, char msSeparator) {
        long clamped = Math.max(0, totalMs);
        long hours = clamped / 3_600_000;
        long minutes = (clamped % 3_600_000) / 60_000;
        long seconds = (clamped % 60_000) / 1_000;
        long millis = clamped % 1_000;
        return String.format("%02d:%02d:%02d%c%03d", hours, minutes, seconds, msSeparator, millis);
    }
}
