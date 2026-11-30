package com.studypack.repository;

import com.studypack.model.TranscriptSegment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TranscriptSegmentRepository extends JpaRepository<TranscriptSegment, UUID> {
    List<TranscriptSegment> findByLectureIdOrderBySegmentIndex(UUID lectureId);
    void deleteByLectureId(UUID lectureId);
}
