package com.studypack.job.steps;

import com.studypack.job.PipelineException;
import com.studypack.job.PipelineStep;
import com.studypack.media.MediaProcessor;
import com.studypack.media.MediaProperties;
import com.studypack.media.StorageService;
import com.studypack.model.AudioChunk;
import com.studypack.model.Job;
import com.studypack.model.Lecture;
import com.studypack.repository.AudioChunkRepository;
import com.studypack.repository.LectureRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class PreprocessStep implements PipelineStep {

    private final StorageService storageService;
    private final MediaProcessor mediaProcessor;
    private final MediaProperties mediaProperties;
    private final AudioChunkRepository audioChunkRepository;
    private final LectureRepository lectureRepository;

    @Override
    public String getName() {
        return "PREPROCESSING";
    }

    @Override
    public Job.JobState getTargetState() {
        return Job.JobState.PREPROCESSING;
    }

    @Override
    public int getProgressWeight() {
        return 10;
    }

    @Override
    @Transactional
    public void execute(Job job) throws PipelineException {
        Lecture lecture = lectureRepository.findById(job.getLecture().getId())
                .orElseThrow(() -> new PipelineException(getName(), "LECTURE_NOT_FOUND", "Lecture not found"));

        Path extractedWav = null;
        try {
            Path inputPath = storageService.load(lecture.getStorageKey());
            extractedWav = mediaProcessor.extractAudio(inputPath);
            int durationSec = mediaProcessor.getAudioDuration(extractedWav);
            lecture.setDurationSeconds(durationSec);
            lectureRepository.save(lecture);

            // Idempotent: remove any previously created chunks for this lecture
            audioChunkRepository.deleteByLectureId(lecture.getId());

            List<MediaProcessor.AudioChunkInfo> chunks = mediaProcessor.chunkAudio(
                    extractedWav,
                    mediaProperties.getChunkDurationSec(),
                    mediaProperties.getChunkOverlapSec()
            );

            UUID userId = lecture.getUser().getId();
            for (int i = 0; i < chunks.size(); i++) {
                MediaProcessor.AudioChunkInfo info = chunks.get(i);
                try {
                    String chunkKey = storageService.storeFile(userId, "chunk_" + i + ".wav", info.file());
                    AudioChunk chunkEntity = AudioChunk.builder()
                            .lecture(lecture)
                            .chunkIndex(i)
                            .startSec(info.startSec())
                            .endSec(info.endSec())
                            .storageKey(chunkKey)
                            .status(AudioChunk.ChunkStatus.PENDING)
                            .build();
                    audioChunkRepository.save(chunkEntity);
                } finally {
                    Files.deleteIfExists(info.file());
                }
            }
            log.info("Preprocessed lecture {} ({}s) into {} chunks", lecture.getId(), durationSec, chunks.size());
        } catch (Exception e) {
            throw new PipelineException(getName(), "PREPROCESS_FAILED", "Media preprocessing failed: " + e.getMessage(), e);
        } finally {
            if (extractedWav != null) {
                try {
                    Files.deleteIfExists(extractedWav);
                } catch (Exception ignored) {}
            }
        }
    }
}
