package com.studypack.repository;

import com.studypack.model.Lecture;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LectureRepository extends JpaRepository<Lecture, UUID> {
    List<Lecture> findAllByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<Lecture> findByUserIdAndContentHash(UUID userId, String contentHash);
}
