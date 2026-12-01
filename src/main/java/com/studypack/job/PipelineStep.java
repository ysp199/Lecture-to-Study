package com.studypack.job;

import com.studypack.model.Job;

public interface PipelineStep {
    String getName();
    Job.JobState getTargetState();
    int getProgressWeight();
    void execute(Job job) throws PipelineException;
}
