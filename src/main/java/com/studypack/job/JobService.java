package com.studypack.job;

import com.studypack.api.dto.JobStatusResponse;
import com.studypack.api.dto.JobStepDetail;
import com.studypack.model.Job;
import com.studypack.model.JobStep;
import com.studypack.model.Lecture;
import com.studypack.repository.JobRepository;
import com.studypack.repository.JobStepRepository;
import com.studypack.repository.LectureRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobService {

    private static final List<String> PIPELINE_STEPS = List.of(
            "PREPROCESSING",
            "TRANSCRIBING",
            "SUMMARIZING",
            "QUIZ_GENERATING"
    );

    private final JobRepository jobRepository;
    private final JobStepRepository jobStepRepository;
    private final LectureRepository lectureRepository;
    private final JobStateMachine stateMachine;

    @Transactional
    public Job createJob(UUID lectureId) {
        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new EntityNotFoundException("Lecture not found: " + lectureId));

        Job job = Job.builder()
                .lecture(lecture)
                .state(Job.JobState.QUEUED)
                .currentStep("QUEUED")
                .progressPct(0)
                .attempts(0)
                .build();
        job = jobRepository.save(job);

        for (String stepName : PIPELINE_STEPS) {
            JobStep step = JobStep.builder()
                    .job(job)
                    .stepName(stepName)
                    .status(JobStep.StepStatus.PENDING)
                    .attempt(0)
                    .build();
            jobStepRepository.save(step);
        }

        log.info("Created job {} for lecture {}", job.getId(), lectureId);
        return job;
    }

    @Transactional(readOnly = true)
    public JobStatusResponse getJobStatus(UUID jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Job not found: " + jobId));

        List<JobStepDetail> stepDetails = jobStepRepository.findByJobIdOrderByStartedAtAsc(jobId).stream()
                .map(s -> new JobStepDetail(
                        s.getStepName(),
                        s.getStatus().name(),
                        s.getAttempt(),
                        s.getStartedAt(),
                        s.getFinishedAt()))
                .toList();

        return new JobStatusResponse(
                job.getId(),
                job.getLecture().getId(),
                job.getState().name(),
                job.getCurrentStep(),
                job.getProgressPct(),
                job.getErrorCode(),
                job.getErrorMessage(),
                job.getStartedAt(),
                job.getFinishedAt(),
                stepDetails
        );
    }

    @Transactional
    public void cancelJob(UUID jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Job not found: " + jobId));
        stateMachine.transition(job, Job.JobState.CANCELLED);
        job.setFinishedAt(Instant.now());
        jobRepository.save(job);
        log.info("Cancelled job {}", jobId);
    }

    @Transactional
    public void retryJob(UUID jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Job not found: " + jobId));

        if (job.getState() != Job.JobState.FAILED) {
            throw new IllegalStateException("Only FAILED jobs can be retried. Current state: " + job.getState());
        }

        List<JobStep> steps = jobStepRepository.findByJobIdOrderByStartedAtAsc(jobId);
        for (JobStep step : steps) {
            if (step.getStatus() == JobStep.StepStatus.FAILED) {
                step.setStatus(JobStep.StepStatus.PENDING);
                step.setErrorMessage(null);
                jobStepRepository.save(step);
            }
        }

        stateMachine.transition(job, Job.JobState.QUEUED);
        job.setErrorCode(null);
        job.setErrorMessage(null);
        job.setFinishedAt(null);
        jobRepository.save(job);
        log.info("Re-queued failed job {} for retry from failed step", jobId);
    }
}
