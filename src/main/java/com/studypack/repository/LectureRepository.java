package com.studypack.repository;

import com.studypack.model.Lecture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LectureRepository extends JpaRepository<Lecture, UUID> {
    List<Lecture> findAllByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<Lecture> findByUserIdAndContentHash(UUID userId, String contentHash);

    @Modifying
    @Query("DELETE FROM Lecture l WHERE l.id = :id")
    void deleteByIdDirectly(@Param("id") UUID id);
}
