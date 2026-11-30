package com.studypack.repository;

import com.studypack.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {
    Optional<Job> findByLectureId(UUID lectureId);
    List<Job> findByLectureIdOrderByCreatedAtDesc(UUID lectureId);

    @Query(value = "SELECT * FROM jobs WHERE state = 'QUEUED' ORDER BY created_at LIMIT 1 FOR UPDATE SKIP LOCKED", nativeQuery = true)
    Optional<Job> findAndLockNextQueuedJob();
}
