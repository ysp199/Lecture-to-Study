package com.studypack.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "study_packs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudyPack {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lecture_id", nullable = false)
    private Lecture lecture;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "summary_json", columnDefinition = "jsonb")
    private String summaryJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "key_terms_json", columnDefinition = "jsonb")
    private String keyTermsJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "quiz_json", columnDefinition = "jsonb")
    private String quizJson;

    @Column(name = "model_name")
    private String modelName;

    @Column(name = "prompt_version")
    private String promptVersion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
