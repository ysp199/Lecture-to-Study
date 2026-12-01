package com.studypack.job.steps;

import com.studypack.job.PipelineException;
import com.studypack.job.PipelineStep;
import com.studypack.model.Job;
import com.studypack.transcription.TranscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class TranscribeStep implements PipelineStep {

    private final TranscriptionService transcriptionService;

    @Override
    public String getName() {
        return "TRANSCRIBING";
    }

    @Override
    public Job.JobState getTargetState() {
        return Job.JobState.TRANSCRIBING;
    }

    @Override
    public int getProgressWeight() {
        return 50;
    }

    @Override
    public void execute(Job job) throws PipelineException {
        try {
            transcriptionService.transcribeLecture(job.getLecture().getId());
        } catch (Exception e) {
            throw new PipelineException(getName(), "TRANSCRIPTION_FAILED", "Transcription failed: " + e.getMessage(), e);
        }
    }
}
