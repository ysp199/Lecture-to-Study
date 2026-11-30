package com.studypack.transcription;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studypack.media.StorageService;
import com.studypack.model.AudioChunk;
import com.studypack.model.Lecture;
import com.studypack.model.TranscriptSegment;
import com.studypack.repository.AudioChunkRepository;
import com.studypack.repository.LectureRepository;
import com.studypack.repository.TranscriptSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.audio.transcription.AudioTranscriptionModel;
import org.springframework.ai.audio.transcription.AudioTranscriptionPrompt;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TranscriptionService {

    private final AudioTranscriptionModel transcriptionModel;
    private final AudioChunkRepository audioChunkRepository;
    private final TranscriptSegmentRepository transcriptSegmentRepository;
    private final LectureRepository lectureRepository;
    private final TranscriptMerger transcriptMerger;
    private final TranscriptionProperties properties;
    private final StorageService storageService;
    private final ObjectMapper objectMapper;

    @Transactional
    public void transcribeLecture(UUID lectureId) {
        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new IllegalArgumentException("Lecture not found: " + lectureId));

        List<AudioChunk> chunks = audioChunkRepository.findByLectureIdOrderByChunkIndex(lectureId);
        if (chunks.isEmpty()) {
            throw new IllegalStateException("No audio chunks found for lecture: " + lectureId);
        }

        // Idempotent: clear any previous partial transcript segments before writing merged result
        transcriptSegmentRepository.deleteByLectureId(lectureId);

        List<TranscriptMerger.ChunkTranscript> chunkTranscripts = new ArrayList<>();
        for (AudioChunk chunk : chunks) {
            List<TranscriptMerger.RawSegment> rawSegments = transcribeChunkWithRetry(chunk);
            chunkTranscripts.add(new TranscriptMerger.ChunkTranscript(chunk.getStartSec(), rawSegments));
        }

        List<TranscriptMerger.MergedSegment> merged = transcriptMerger.merge(chunkTranscripts);
        List<TranscriptSegment> entities = merged.stream()
                .map(seg -> TranscriptSegment.builder()
                        .lecture(lecture)
                        .segmentIndex(seg.index())
                        .startMs(seg.startMs())
                        .endMs(seg.endMs())
                        .text(seg.text())
                        .build())
                .toList();

        transcriptSegmentRepository.saveAll(entities);
        log.info("Saved {} merged transcript segments for lecture {}", entities.size(), lectureId);
    }

    private List<TranscriptMerger.RawSegment> transcribeChunkWithRetry(AudioChunk chunk) {
        int maxRetries = Math.max(1, properties.getMaxRetries());
        long delayMs = properties.getRetryDelayMs();
        Exception lastException = null;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                chunk.setStatus(AudioChunk.ChunkStatus.TRANSCRIBING);
                audioChunkRepository.save(chunk);

                Path chunkPath = storageService.load(chunk.getStorageKey());
                AudioTranscriptionPrompt prompt = new AudioTranscriptionPrompt(new FileSystemResource(chunkPath));
                AudioTranscriptionResponse response = transcriptionModel.call(prompt);

                String output = response.getResult() != null ? response.getResult().getOutput() : "";
                List<TranscriptMerger.RawSegment> segments = parseTranscriptionOutput(output, chunk);

                chunk.setStatus(AudioChunk.ChunkStatus.COMPLETED);
                audioChunkRepository.save(chunk);
                return segments;
            } catch (Exception e) {
                lastException = e;
                log.warn("Transcription attempt {}/{} failed for chunk {}: {}",
                        attempt, maxRetries, chunk.getId(), e.getMessage());
                if (attempt < maxRetries) {
                    try {
                        Thread.sleep(delayMs * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Transcription interrupted", ie);
                    }
                }
            }
        }

        chunk.setStatus(AudioChunk.ChunkStatus.FAILED);
        audioChunkRepository.save(chunk);
        throw new RuntimeException("Failed to transcribe chunk " + chunk.getId() + " after " + maxRetries + " attempts", lastException);
    }

    private List<TranscriptMerger.RawSegment> parseTranscriptionOutput(String output, AudioChunk chunk) {
        if (output == null || output.isBlank()) {
            return List.of();
        }

        // If the local whisper server returned verbose JSON in the output string, parse segments
        String trimmed = output.trim();
        if (trimmed.startsWith("{")) {
            try {
                JsonNode root = objectMapper.readTree(trimmed);
                if (root.has("segments") && root.get("segments").isArray()) {
                    List<TranscriptMerger.RawSegment> parsed = new ArrayList<>();
                    for (JsonNode node : root.get("segments")) {
                        long startMs = Math.round(node.path("start").asDouble(0.0) * 1000.0);
                        long endMs = Math.round(node.path("end").asDouble(0.0) * 1000.0);
                        String text = node.path("text").asText("").trim();
                        if (!text.isEmpty()) {
                            parsed.add(new TranscriptMerger.RawSegment(startMs, endMs, text));
                        }
                    }
                    if (!parsed.isEmpty()) {
                        return parsed;
                    }
                }
            } catch (Exception e) {
                log.debug("Output was not verbose JSON, falling back to sentence splitting: {}", e.getMessage());
            }
        }

        // Fallback: split plain text into sentences distributed across chunk duration
        long chunkDurationMs = Math.max(1000L, Math.round((chunk.getEndSec() - chunk.getStartSec()) * 1000.0));
        String[] sentences = trimmed.split("(?<=[.!?])\\s+");
        List<TranscriptMerger.RawSegment> segments = new ArrayList<>();
        long stepMs = chunkDurationMs / Math.max(1, sentences.length);
        for (int i = 0; i < sentences.length; i++) {
            String sentence = sentences[i].trim();
            if (!sentence.isEmpty()) {
                long start = i * stepMs;
                long end = (i == sentences.length - 1) ? chunkDurationMs : (i + 1) * stepMs;
                segments.add(new TranscriptMerger.RawSegment(start, end, sentence));
            }
        }
        return segments;
    }
}
