package com.studypack.job.steps;

import com.studypack.generation.StudyPackGenerator;
import com.studypack.job.PipelineException;
import com.studypack.job.PipelineStep;
import com.studypack.model.Job;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(4)
@RequiredArgsConstructor
public class QuizStep implements PipelineStep {

    private final StudyPackGenerator studyPackGenerator;

    @Override
    public String getName() {
        return "QUIZ_GENERATING";
    }

    @Override
    public Job.JobState getTargetState() {
        return Job.JobState.QUIZ_GENERATING;
    }

    @Override
    public int getProgressWeight() {
        return 15;
    }

    @Override
    public void execute(Job job) throws PipelineException {
        try {
            studyPackGenerator.generateQuiz(job.getLecture().getId());
        } catch (Exception e) {
            throw new PipelineException(getName(), "QUIZ_GENERATION_FAILED", "Quiz generation failed: " + e.getMessage(), e);
        }
    }
}
