package com.studypack.job;

import com.studypack.model.Job;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class JobStateMachine {

    private static final Map<Job.JobState, Set<Job.JobState>> ALLOWED_TRANSITIONS = new EnumMap<>(Job.JobState.class);

    static {
        ALLOWED_TRANSITIONS.put(Job.JobState.QUEUED, EnumSet.of(
                Job.JobState.FETCHING, Job.JobState.PREPROCESSING, Job.JobState.TRANSCRIBING,
                Job.JobState.SUMMARIZING, Job.JobState.QUIZ_GENERATING,
                Job.JobState.FAILED, Job.JobState.CANCELLED));
        ALLOWED_TRANSITIONS.put(Job.JobState.FETCHING, EnumSet.of(
                Job.JobState.PREPROCESSING, Job.JobState.FAILED, Job.JobState.CANCELLED));
        ALLOWED_TRANSITIONS.put(Job.JobState.PREPROCESSING, EnumSet.of(
                Job.JobState.TRANSCRIBING, Job.JobState.FAILED, Job.JobState.CANCELLED));
        ALLOWED_TRANSITIONS.put(Job.JobState.TRANSCRIBING, EnumSet.of(
                Job.JobState.SUMMARIZING, Job.JobState.FAILED, Job.JobState.CANCELLED));
        ALLOWED_TRANSITIONS.put(Job.JobState.SUMMARIZING, EnumSet.of(
                Job.JobState.QUIZ_GENERATING, Job.JobState.FAILED, Job.JobState.CANCELLED));
        ALLOWED_TRANSITIONS.put(Job.JobState.QUIZ_GENERATING, EnumSet.of(
                Job.JobState.COMPLETED, Job.JobState.FAILED, Job.JobState.CANCELLED));
        ALLOWED_TRANSITIONS.put(Job.JobState.FAILED, EnumSet.of(
                Job.JobState.QUEUED, Job.JobState.PREPROCESSING, Job.JobState.TRANSCRIBING,
                Job.JobState.SUMMARIZING, Job.JobState.QUIZ_GENERATING, Job.JobState.CANCELLED));
        ALLOWED_TRANSITIONS.put(Job.JobState.COMPLETED, EnumSet.noneOf(Job.JobState.class));
        ALLOWED_TRANSITIONS.put(Job.JobState.CANCELLED, EnumSet.noneOf(Job.JobState.class));
    }

    public Set<Job.JobState> getAllowedTransitions(Job.JobState current) {
        return ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(Job.JobState.class));
    }

    public void transition(Job job, Job.JobState newState) {
        Job.JobState current = job.getState();
        if (current == newState) {
            return;
        }
        Set<Job.JobState> allowed = getAllowedTransitions(current);
        if (!allowed.contains(newState)) {
            throw new IllegalStateException(
                    "Invalid job state transition from " + current + " to " + newState);
        }
        job.setState(newState);
    }
}
