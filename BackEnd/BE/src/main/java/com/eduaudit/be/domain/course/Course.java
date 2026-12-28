package com.eduaudit.be.domain.course;

import com.eduaudit.be.domain.user.User;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "courses")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 8)
    private String courseCode;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "instructor_id", nullable = false)
    private User instructor;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(columnDefinition = "bytea")
    @Basic(fetch = FetchType.LAZY)
    private byte[] syllabusData;

    private String syllabusOriginalFileName;

    private String syllabusContentType;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String syllabusText;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String learningObjectives;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public List<String> getLearningObjectivesList() {
        if (learningObjectives == null || learningObjectives.isBlank()) {
            return List.of();
        }
        return Arrays.stream(learningObjectives.split("\\R"))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
    }

    public void updateBasicInfo(String name, String syllabusText, List<String> learningObjectives) {
        this.name = name;
        this.syllabusText = syllabusText;
        this.learningObjectives = joinLearningObjectives(learningObjectives);
    }

    public void updateLearningObjectives(List<String> learningObjectives) {
        this.learningObjectives = joinLearningObjectives(learningObjectives);
    }

    private String joinLearningObjectives(List<String> learningObjectives) {
        if (learningObjectives == null || learningObjectives.isEmpty()) {
            return "";
        }
        return learningObjectives.stream()
                .map(value -> value == null ? "" : value.trim())
                .filter(value -> !value.isBlank())
                .distinct()
                .collect(Collectors.joining("\n"));
    }
}
