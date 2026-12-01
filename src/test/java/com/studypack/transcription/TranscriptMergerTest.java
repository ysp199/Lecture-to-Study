package com.studypack.transcription;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TranscriptMergerTest {

    private final TranscriptMerger merger = new TranscriptMerger();

    @Test
    @DisplayName("Empty input returns empty list")
    void emptyInput() {
        assertTrue(merger.merge(List.of()).isEmpty());
    }

    @Test
    @DisplayName("Single chunk passes through with re-indexed segments")
    void singleChunk() {
        var chunk = new TranscriptMerger.ChunkTranscript(0.0, List.of(
                new TranscriptMerger.RawSegment(0, 2000, "Hello class."),
                new TranscriptMerger.RawSegment(2000, 5000, "Today we cover CAP theorem.")
        ));

        var merged = merger.merge(List.of(chunk));
        assertEquals(2, merged.size());
        assertEquals(0, merged.get(0).index());
        assertEquals(1, merged.get(1).index());
        assertEquals(5000, merged.get(1).endMs());
    }

    @Test
    @DisplayName("Multiple chunks re-offset timestamps and deduplicate overlap")
    void multipleChunksWithOverlap() {
        var chunk1 = new TranscriptMerger.ChunkTranscript(0.0, List.of(
                new TranscriptMerger.RawSegment(0, 5000, "Welcome to distributed systems."),
                new TranscriptMerger.RawSegment(5000, 10000, "Partition tolerance means the network can drop messages.")
        ));
        var chunk2 = new TranscriptMerger.ChunkTranscript(8.0, List.of(
                new TranscriptMerger.RawSegment(0, 2500, "network can drop messages. Consistency ensures every read sees the latest write.")
        ));

        var merged = merger.merge(List.of(chunk1, chunk2));
        assertEquals(3, merged.size());
        assertEquals("Consistency ensures every read sees the latest write.", merged.get(2).text());
        assertTrue(merged.get(2).startMs() >= 10000);
    }
}
