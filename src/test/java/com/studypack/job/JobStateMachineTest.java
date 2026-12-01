package com.studypack.job;

import com.studypack.model.Job;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JobStateMachineTest {

    private final JobStateMachine stateMachine = new JobStateMachine();

    @Test
    @DisplayName("Valid sequential pipeline transitions succeed")
    void validSequentialTransitions() {
        Job job = Job.builder().state(Job.JobState.QUEUED).build();

        stateMachine.transition(job, Job.JobState.PREPROCESSING);
        assertEquals(Job.JobState.PREPROCESSING, job.getState());

        stateMachine.transition(job, Job.JobState.TRANSCRIBING);
        assertEquals(Job.JobState.TRANSCRIBING, job.getState());

        stateMachine.transition(job, Job.JobState.SUMMARIZING);
        assertEquals(Job.JobState.SUMMARIZING, job.getState());

        stateMachine.transition(job, Job.JobState.QUIZ_GENERATING);
        assertEquals(Job.JobState.QUIZ_GENERATING, job.getState());

        stateMachine.transition(job, Job.JobState.COMPLETED);
        assertEquals(Job.JobState.COMPLETED, job.getState());
    }

    @Test
    @DisplayName("Any active state can transition to FAILED or CANCELLED")
    void failureAndCancellationAllowed() {
        Job failedJob = Job.builder().state(Job.JobState.TRANSCRIBING).build();
        stateMachine.transition(failedJob, Job.JobState.FAILED);
        assertEquals(Job.JobState.FAILED, failedJob.getState());

        Job cancelledJob = Job.builder().state(Job.JobState.SUMMARIZING).build();
        stateMachine.transition(cancelledJob, Job.JobState.CANCELLED);
        assertEquals(Job.JobState.CANCELLED, cancelledJob.getState());
    }

    @Test
    @DisplayName("QUEUED can resume directly to later steps on retry")
    void queuedCanResumeToLaterSteps() {
        Job job = Job.builder().state(Job.JobState.QUEUED).build();
        stateMachine.transition(job, Job.JobState.TRANSCRIBING);
        assertEquals(Job.JobState.TRANSCRIBING, job.getState());
    }

    @Test
    @DisplayName("Invalid transition from COMPLETED throws IllegalStateException")
    void invalidTransitionThrows() {
        Job job = Job.builder().state(Job.JobState.COMPLETED).build();
        assertThrows(IllegalStateException.class, () -> stateMachine.transition(job, Job.JobState.QUEUED));
    }
}
