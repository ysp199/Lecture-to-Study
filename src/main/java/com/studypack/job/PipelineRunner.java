package com.studypack.job;

import com.studypack.model.Job;
import com.studypack.model.JobStep;
import com.studypack.repository.JobRepository;
import com.studypack.repository.JobStepRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PipelineRunner {

    private final List<PipelineStep> steps;
    private final JobRepository jobRepository;
    private final JobStepRepository jobStepRepository;
    private final JobStateMachine stateMachine;

    public void runPipeline(Job job) {
        log.info("Starting pipeline for job={} lecture={}", job.getId(), job.getLecture().getId());

        if (job.getStartedAt() == null) {
            job.setStartedAt(Instant.now());
        }
        job.setAttempts(job.getAttempts() + 1);
        job.setHeartbeatAt(Instant.now());
        jobRepository.save(job);

        int totalWeight = steps.stream().mapToInt(PipelineStep::getProgressWeight).sum();
        int completedWeight = 0;

        for (PipelineStep step : steps) {
            // Re-check cancellation before each step
            Job freshJob = jobRepository.findById(job.getId()).orElse(job);
            if (freshJob.getState() == Job.JobState.CANCELLED) {
                log.info("Job {} was cancelled; stopping pipeline", job.getId());
                return;
            }

            JobStep stepRecord = jobStepRepository.findByJobIdAndStepName(job.getId(), step.getName())
                    .orElseGet(() -> JobStep.builder()
                            .job(job)
                            .stepName(step.getName())
                            .status(JobStep.StepStatus.PENDING)
                            .attempt(0)
                            .build());

            if (stepRecord.getStatus() == JobStep.StepStatus.COMPLETED) {
                completedWeight += step.getProgressWeight();
                log.debug("Skipping already completed step {} for job {}", step.getName(), job.getId());
                continue;
            }

            try {
                stateMachine.transition(job, step.getTargetState());
                job.setCurrentStep(step.getName());
                job.setHeartbeatAt(Instant.now());
                jobRepository.save(job);

                stepRecord.setStatus(JobStep.StepStatus.RUNNING);
                stepRecord.setAttempt(stepRecord.getAttempt() + 1);
                stepRecord.setStartedAt(Instant.now());
                stepRecord.setErrorMessage(null);
                jobStepRepository.save(stepRecord);

                step.execute(job);

                stepRecord.setStatus(JobStep.StepStatus.COMPLETED);
                stepRecord.setFinishedAt(Instant.now());
                jobStepRepository.save(stepRecord);

                completedWeight += step.getProgressWeight();
                int pct = totalWeight > 0 ? Math.min(99, (completedWeight * 100) / totalWeight) : 0;
                job.setProgressPct(pct);
                job.setHeartbeatAt(Instant.now());
                jobRepository.save(job);

                log.info("Completed step {} for job {} ({}%)", step.getName(), job.getId(), pct);
            } catch (PipelineException pe) {
                markFailed(job, stepRecord, pe.getErrorCode(), pe.getMessage(), pe);
                return;
            } catch (Exception e) {
                markFailed(job, stepRecord, "UNEXPECTED_ERROR", e.getMessage(), e);
                return;
            }
        }

        stateMachine.transition(job, Job.JobState.COMPLETED);
        job.setCurrentStep("COMPLETED");
        job.setProgressPct(100);
        job.setFinishedAt(Instant.now());
        job.setHeartbeatAt(Instant.now());
        jobRepository.save(job);
        log.info("Pipeline completed successfully for job={}", job.getId());
    }

    private void markFailed(Job job, JobStep stepRecord, String errorCode, String message, Exception e) {
        log.error("Step {} failed for job {}: {}", stepRecord.getStepName(), job.getId(), message, e);
        stepRecord.setStatus(JobStep.StepStatus.FAILED);
        stepRecord.setErrorMessage(message);
        stepRecord.setFinishedAt(Instant.now());
        jobStepRepository.save(stepRecord);

        stateMachine.transition(job, Job.JobState.FAILED);
        job.setErrorCode(errorCode);
        job.setErrorMessage(message);
        job.setFinishedAt(Instant.now());
        jobRepository.save(job);
    }
}
