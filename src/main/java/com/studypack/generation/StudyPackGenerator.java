package com.studypack.generation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studypack.generation.schema.GeneratedKeyTerms;
import com.studypack.generation.schema.GeneratedQuiz;
import com.studypack.generation.schema.GeneratedSummary;
import com.studypack.model.Lecture;
import com.studypack.model.StudyPack;
import com.studypack.model.TranscriptSegment;
import com.studypack.repository.LectureRepository;
import com.studypack.repository.StudyPackRepository;
import com.studypack.repository.TranscriptSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyPackGenerator {

    private final SummaryGenerator summaryGenerator;
    private final KeyTermExtractor keyTermExtractor;
    private final QuizGenerator quizGenerator;
    private final TranscriptSegmentRepository transcriptSegmentRepository;
    private final StudyPackRepository studyPackRepository;
    private final LectureRepository lectureRepository;
    private final GenerationProperties properties;
    private final ObjectMapper objectMapper;

    @Transactional
    public StudyPack generateSummaryAndTerms(UUID lectureId) {
        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new IllegalArgumentException("Lecture not found: " + lectureId));

        List<TranscriptSegment> segments = transcriptSegmentRepository.findByLectureIdOrderBySegmentIndex(lectureId);
        if (segments.isEmpty()) {
            throw new IllegalStateException("No transcript segments found for lecture: " + lectureId);
        }

        GeneratedSummary summary = summaryGenerator.generateSummary(segments);
        GeneratedKeyTerms keyTerms = keyTermExtractor.extract(segments, summary);

        StudyPack pack = studyPackRepository.findByLectureId(lectureId)
                .orElseGet(() -> StudyPack.builder()
                        .lecture(lecture)
                        .modelName(properties.getModelName())
                        .promptVersion(properties.getPromptVersion())
                        .quizJson("{\"questions\":[]}")
                        .build());

        pack.setSummaryJson(toJson(summary));
        pack.setKeyTermsJson(toJson(keyTerms.terms()));
        return studyPackRepository.save(pack);
    }

    @Transactional
    public StudyPack generateQuiz(UUID lectureId) {
        StudyPack pack = studyPackRepository.findByLectureId(lectureId)
                .orElseThrow(() -> new IllegalStateException("StudyPack summary must be generated before quiz for lecture: " + lectureId));

        List<TranscriptSegment> segments = transcriptSegmentRepository.findByLectureIdOrderBySegmentIndex(lectureId);
        GeneratedSummary summary = fromJson(pack.getSummaryJson(), GeneratedSummary.class);
        List<GeneratedKeyTerms.GeneratedKeyTerm> termList = List.of(
                fromJson(pack.getKeyTermsJson(), GeneratedKeyTerms.GeneratedKeyTerm[].class));
        GeneratedKeyTerms keyTerms = new GeneratedKeyTerms(termList);

        GeneratedQuiz quiz = quizGenerator.generate(segments, summary, keyTerms);
        pack.setQuizJson(toJson(quiz));
        return studyPackRepository.save(pack);
    }

    @Transactional
    public StudyPack generate(UUID lectureId) {
        generateSummaryAndTerms(lectureId);
        return generateQuiz(lectureId);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize study pack JSON", e);
        }
    }

    private <T> T fromJson(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize study pack JSON", e);
        }
    }
}
