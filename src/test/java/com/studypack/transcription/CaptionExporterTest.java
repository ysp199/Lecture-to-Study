package com.studypack.transcription;

import com.studypack.model.TranscriptSegment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CaptionExporterTest {

    private final CaptionExporter exporter = new CaptionExporter();

    @Test
    @DisplayName("Exports valid SRT format with comma millisecond separator")
    void exportsSrt() {
        List<TranscriptSegment> segments = List.of(
                TranscriptSegment.builder().segmentIndex(0).startMs(0L).endMs(2500L).text("Hello world").build(),
                TranscriptSegment.builder().segmentIndex(1).startMs(3661050L).endMs(3665000L).text("One hour in").build()
        );

        String srt = exporter.toSrt(segments);
        assertTrue(srt.contains("1\n00:00:00,000 --> 00:00:02,500\nHello world"));
        assertTrue(srt.contains("2\n01:01:01,050 --> 01:01:05,000\nOne hour in"));
    }

    @Test
    @DisplayName("Exports valid WebVTT format with WEBVTT header and dot millisecond separator")
    void exportsVtt() {
        List<TranscriptSegment> segments = List.of(
                TranscriptSegment.builder().segmentIndex(0).startMs(1200L).endMs(4800L).text("First line").build()
        );

        String vtt = exporter.toVtt(segments);
        assertTrue(vtt.startsWith("WEBVTT\n\n"));
        assertTrue(vtt.contains("00:00:01.200 --> 00:00:04.800\nFirst line"));
    }

    @Test
    @DisplayName("Empty segments return empty SRT and header-only VTT")
    void emptySegments() {
        assertEquals("", exporter.toSrt(List.of()));
        assertEquals("WEBVTT\n\n", exporter.toVtt(List.of()));
    }
}
