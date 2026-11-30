package com.studypack.repository;

import com.studypack.model.JobStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobStepRepository extends JpaRepository<JobStep, UUID> {
    List<JobStep> findByJobIdOrderByStartedAtAsc(UUID jobId);
    Optional<JobStep> findByJobIdAndStepName(UUID jobId, String stepName);
}
