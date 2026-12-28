package com.eduaudit.be.domain.job;

import com.eduaudit.be.domain.user.User;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_jobs")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class AuditJob {
    private static final int DEBUG_GUIDELINE_MAX_LENGTH = 8_000;
    private static final int DEBUG_AUDIT_RESULT_MAX_LENGTH = 20_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String jobId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private JobStatus status = JobStatus.QUEUED;

    private String title;

    private Long courseId;

    private String originalFileName;

    @Builder.Default
    private int progress = 0;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String transcription;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String auditResult;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String postContent;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String debugGuidelineContent;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String debugAuditResultRaw;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(columnDefinition = "bytea")
    @Basic(fetch = FetchType.LAZY)
    private byte[] recordingData;

    private String recordingMimeType;

    private String errorMessage;

    private LocalDateTime completedAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public void updateStatus(JobStatus status) {
        this.status = status;
    }

    public void updateProgress(int progress) {
        this.progress = progress;
    }

    public void saveTranscript(String transcript) {
        this.transcription = transcript;
    }

    public void complete(String transcription, String auditResult) {
        this.transcription = transcription;
        this.auditResult = auditResult;
        this.status = JobStatus.COMPLETED;
        this.progress = 100;
        this.completedAt = LocalDateTime.now();
    }

    public void saveDebugSnapshots(String guidelineContent, String rawAuditResult) {
        this.debugGuidelineContent = sanitizeSnapshot(guidelineContent, DEBUG_GUIDELINE_MAX_LENGTH);
        this.debugAuditResultRaw = sanitizeSnapshot(rawAuditResult, DEBUG_AUDIT_RESULT_MAX_LENGTH);
    }

    public void fail(String errorMessage) {
        this.errorMessage = errorMessage;
        this.status = JobStatus.FAILED;
    }

    public void updatePostMeta(String title, String content, Long courseId) {
        this.title = title;
        this.postContent = content;
        this.courseId = courseId;
    }

    private static String sanitizeSnapshot(String value, int maxLength) {
        if (value == null) {
            return null;
        }

        StringBuilder sanitized = new StringBuilder(value.length());
        value.codePoints().forEach(codePoint -> {
            if (codePoint == '\n' || codePoint == '\r' || codePoint == '\t' || !Character.isISOControl(codePoint)) {
                sanitized.appendCodePoint(codePoint);
            }
        });

        String normalized = sanitized.toString().trim();
        if (normalized.isBlank()) {
            return null;
        }

        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, maxLength);
    }
}
