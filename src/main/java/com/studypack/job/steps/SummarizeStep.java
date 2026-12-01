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
@Order(3)
@RequiredArgsConstructor
public class SummarizeStep implements PipelineStep {

    private final StudyPackGenerator studyPackGenerator;

    @Override
    public String getName() {
        return "SUMMARIZING";
    }

    @Override
    public Job.JobState getTargetState() {
        return Job.JobState.SUMMARIZING;
    }

    @Override
    public int getProgressWeight() {
        return 25;
    }

    @Override
    public void execute(Job job) throws PipelineException {
        try {
            studyPackGenerator.generateSummaryAndTerms(job.getLecture().getId());
        } catch (Exception e) {
            throw new PipelineException(getName(), "SUMMARIZATION_FAILED", "Summary generation failed: " + e.getMessage(), e);
        }
    }
}
