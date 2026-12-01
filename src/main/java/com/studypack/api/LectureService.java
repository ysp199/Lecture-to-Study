package com.studypack.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studypack.api.dto.*;
import com.studypack.generation.schema.GeneratedKeyTerms;
import com.studypack.generation.schema.GeneratedQuiz;
import com.studypack.generation.schema.GeneratedSummary;
import com.studypack.job.JobService;
import com.studypack.media.StorageService;
import com.studypack.model.*;
import com.studypack.repository.*;
import com.studypack.transcription.CaptionExporter;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LectureService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("mp3", "wav", "m4a", "mp4", "webm");
    private static final long MAX_FILE_SIZE_BYTES = 500L * 1024 * 1024;

    private final LectureRepository lectureRepository;
    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final AudioChunkRepository audioChunkRepository;
    private final TranscriptSegmentRepository transcriptSegmentRepository;
    private final StudyPackRepository studyPackRepository;
    private final StorageService storageService;
    private final JobService jobService;
    private final CaptionExporter captionExporter;
    private final ObjectMapper objectMapper;

    @Transactional
    public LectureUploadResponse createFromUpload(MultipartFile file, String title, UUID userId) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File exceeds maximum allowed size of 500 MB");
        }

        String originalFilename = file.getOriginalFilename();
        String ext = FilenameUtils.getExtension(originalFilename != null ? originalFilename : "").toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException(
                    "Unsupported file type '" + ext + "'. Allowed types: " + String.join(", ", ALLOWED_EXTENSIONS));
        }

        String contentHash = computeSha256(file);
        Optional<Lecture> existing = lectureRepository.findByUserIdAndContentHash(userId, contentHash);
        if (existing.isPresent()) {
            Lecture existingLecture = existing.get();
            UUID existingJobId = jobRepository.findByLectureIdOrderByCreatedAtDesc(existingLecture.getId())
                    .stream().findFirst().map(Job::getId).orElse(null);
            log.info("Deduplicated upload for user {} matching lecture {}", userId, existingLecture.getId());
            return new LectureUploadResponse(
                    existingLecture.getId(),
                    existingJobId,
                    "Duplicate lecture detected; returning existing lecture"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));

        String storageKey;
        try (InputStream in = file.getInputStream()) {
            storageKey = storageService.store(userId, originalFilename, in);
        }

        String resolvedTitle = (title != null && !title.isBlank())
                ? title.trim()
                : FilenameUtils.getBaseName(originalFilename);

        Lecture lecture = Lecture.builder()
                .user(user)
                .title(resolvedTitle)
                .sourceType(Lecture.SourceType.UPLOAD)
                .storageKey(storageKey)
                .originalFilename(originalFilename)
                .mimeType(file.getContentType())
                .fileSizeBytes(file.getSize())
                .contentHash(contentHash)
                .language("en")
                .build();
        lecture = lectureRepository.save(lecture);

        Job job = jobService.createJob(lecture.getId());
        return new LectureUploadResponse(lecture.getId(), job.getId(), "Lecture uploaded and queued for processing");
    }

    @Transactional(readOnly = true)
    public List<LectureListItem> getLectures(UUID userId) {
        return lectureRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(lecture -> {
                    Optional<Job> latestJob = jobRepository.findByLectureIdOrderByCreatedAtDesc(lecture.getId())
                            .stream().findFirst();
                    String status = latestJob.map(j -> j.getState().name()).orElse("UNKNOWN");
                    int progress = latestJob.map(Job::getProgressPct).orElse(0);
                    UUID jobId = latestJob.map(Job::getId).orElse(null);
                    return new LectureListItem(
                            lecture.getId(),
                            lecture.getTitle(),
                            lecture.getSourceType().name(),
                            lecture.getDurationSeconds(),
                            status,
                            progress,
                            jobId,
                            lecture.getCreatedAt()
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public LectureDetailResponse getLectureDetail(UUID lectureId, UUID userId) {
        Lecture lecture = findOwnedLecture(lectureId, userId);
        boolean hasStudyPack = studyPackRepository.findByLectureId(lectureId).isPresent();
        Optional<Job> latestJob = jobRepository.findByLectureIdOrderByCreatedAtDesc(lectureId)
                .stream().findFirst();

        return new LectureDetailResponse(
                lecture.getId(),
                lecture.getTitle(),
                lecture.getSourceType().name(),
                lecture.getSourceUrl(),
                lecture.getDurationSeconds(),
                lecture.getLanguage(),
                hasStudyPack,
                latestJob.map(Job::getId).orElse(null),
                latestJob.map(j -> j.getState().name()).orElse("UNKNOWN"),
                lecture.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Object getTranscript(UUID lectureId, String format, UUID userId) {
        findOwnedLecture(lectureId, userId);
        List<TranscriptSegment> segments = transcriptSegmentRepository.findByLectureIdOrderBySegmentIndex(lectureId);

        if ("srt".equalsIgnoreCase(format)) {
            return captionExporter.toSrt(segments);
        }
        if ("vtt".equalsIgnoreCase(format)) {
            return captionExporter.toVtt(segments);
        }

        List<SegmentDto> dtoList = segments.stream()
                .map(s -> new SegmentDto(s.getSegmentIndex(), s.getStartMs(), s.getEndMs(), s.getText()))
                .toList();
        return new TranscriptResponse(lectureId, dtoList);
    }

    @Transactional(readOnly = true)
    public StudyPackResponse getStudyPack(UUID lectureId, UUID userId) {
        findOwnedLecture(lectureId, userId);
        StudyPack pack = studyPackRepository.findByLectureId(lectureId)
                .orElseThrow(() -> new EntityNotFoundException("Study pack not yet generated for lecture: " + lectureId));

        GeneratedSummary genSummary = readJson(pack.getSummaryJson(), GeneratedSummary.class);
        GeneratedKeyTerms.GeneratedKeyTerm[] genTerms = readJson(pack.getKeyTermsJson(), GeneratedKeyTerms.GeneratedKeyTerm[].class);
        GeneratedQuiz genQuiz = readJson(pack.getQuizJson(), GeneratedQuiz.class);

        SummaryDto summaryDto = new SummaryDto(
                genSummary.tldr(),
                genSummary.sections().stream()
                        .map(s -> new SectionNote(s.heading(), s.content(), s.startTimestampSec(), s.endTimestampSec()))
                        .toList(),
                genSummary.keyTakeaways()
        );

        List<KeyTermDto> keyTerms = java.util.Arrays.stream(genTerms)
                .map(t -> new KeyTermDto(t.term(), t.definition(), t.firstSeenTimestampSec(), t.importance()))
                .toList();

        QuizDto quizDto = new QuizDto(
                genQuiz.questions().stream()
                        .map(q -> new QuizQuestionDto(
                                q.type(), q.question(), q.options(), q.correctIndex(),
                                q.explanation(), q.sourceTimestampSec(), q.difficulty()))
                        .toList()
        );

        return new StudyPackResponse(
                pack.getId(),
                lectureId,
                summaryDto,
                keyTerms,
                quizDto,
                pack.getModelName(),
                pack.getPromptVersion(),
                pack.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public MediaResourceInfo getMediaResource(UUID lectureId, UUID userId) {
        Lecture lecture = findOwnedLecture(lectureId, userId);
        Path path = storageService.load(lecture.getStorageKey());
        return new MediaResourceInfo(new FileSystemResource(path), lecture.getMimeType(), lecture.getOriginalFilename());
    }

    public record MediaResourceInfo(Resource resource, String mimeType, String filename) {}

    @Transactional
    public void deleteLecture(UUID lectureId, UUID userId) {
        Lecture lecture = findOwnedLecture(lectureId, userId);
        List<AudioChunk> chunks = audioChunkRepository.findByLectureIdOrderByChunkIndex(lectureId);
        for (AudioChunk chunk : chunks) {
            storageService.delete(chunk.getStorageKey());
        }
        storageService.delete(lecture.getStorageKey());
        lectureRepository.deleteByIdDirectly(lectureId);
        log.info("Deleted lecture {} and all derived assets", lectureId);
    }

    private Lecture findOwnedLecture(UUID lectureId, UUID userId) {
        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new EntityNotFoundException("Lecture not found: " + lectureId));
        if (!lecture.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have access to this lecture");
        }
        return lecture;
    }

    private String computeSha256(MultipartFile file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            try (InputStream is = file.getInputStream()) {
                int read;
                while ((read = is.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    private <T> T readJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize JSON from study pack", e);
        }
    }
}
