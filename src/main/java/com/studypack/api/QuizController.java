package com.studypack.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studypack.api.dto.QuizAnswerFeedback;
import com.studypack.api.dto.QuizResultResponse;
import com.studypack.api.dto.QuizSubmissionRequest;
import com.studypack.generation.schema.GeneratedQuiz;
import com.studypack.model.QuizAttempt;
import com.studypack.model.StudyPack;
import com.studypack.model.User;
import com.studypack.repository.QuizAttemptRepository;
import com.studypack.repository.StudyPackRepository;
import com.studypack.repository.UserRepository;
import com.studypack.security.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/study-packs")
@RequiredArgsConstructor
public class QuizController {

    private final StudyPackRepository studyPackRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;
    private final ObjectMapper objectMapper;

    @PostMapping("/{id}/attempts")
    public QuizResultResponse submitQuiz(
            @PathVariable UUID id,
            @Valid @RequestBody QuizSubmissionRequest request) throws JsonProcessingException {

        StudyPack pack = studyPackRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Study pack not found: " + id));

        GeneratedQuiz quiz = objectMapper.readValue(pack.getQuizJson(), GeneratedQuiz.class);
        List<GeneratedQuiz.GeneratedQuestion> questions = quiz.questions();
        List<Integer> selectedAnswers = request.answers();

        if (selectedAnswers.size() != questions.size()) {
            throw new IllegalArgumentException(
                    "Expected " + questions.size() + " answers, got " + selectedAnswers.size());
        }

        int score = 0;
        List<QuizAnswerFeedback> feedback = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            GeneratedQuiz.GeneratedQuestion q = questions.get(i);
            int selected = selectedAnswers.get(i) != null ? selectedAnswers.get(i) : -1;
            boolean correct = selected == q.correctIndex();
            if (correct) {
                score++;
            }
            feedback.add(new QuizAnswerFeedback(i, correct, selected, q.correctIndex(), q.explanation()));
        }

        User user = userRepository.findById(currentUser.getCurrentUserId())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        QuizAttempt attempt = QuizAttempt.builder()
                .user(user)
                .studyPack(pack)
                .answersJson(objectMapper.writeValueAsString(selectedAnswers))
                .score(score)
                .totalQuestions(questions.size())
                .build();
        attempt = quizAttemptRepository.save(attempt);

        return new QuizResultResponse(attempt.getId(), score, questions.size(), feedback);
    }

    @GetMapping("/{id}/attempts")
    public List<QuizAttemptSummary> listAttempts(@PathVariable UUID id) {
        return quizAttemptRepository.findByStudyPackIdOrderByTakenAtDesc(id).stream()
                .map(a -> new QuizAttemptSummary(a.getId(), a.getScore(), a.getTotalQuestions(), a.getTakenAt()))
                .toList();
    }

    public record QuizAttemptSummary(UUID id, int score, int totalQuestions, java.time.Instant takenAt) {}
}
