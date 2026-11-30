package com.studypack.repository;

import com.studypack.model.StudyPack;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface StudyPackRepository extends JpaRepository<StudyPack, UUID> {
    Optional<StudyPack> findByLectureId(UUID lectureId);
}
