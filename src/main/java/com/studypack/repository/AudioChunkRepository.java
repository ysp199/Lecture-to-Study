package com.studypack.repository;

import com.studypack.model.AudioChunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AudioChunkRepository extends JpaRepository<AudioChunk, UUID> {
    List<AudioChunk> findByLectureIdOrderByChunkIndex(UUID lectureId);
    void deleteByLectureId(UUID lectureId);
}
