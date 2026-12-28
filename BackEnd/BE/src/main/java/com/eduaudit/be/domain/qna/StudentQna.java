package com.eduaudit.be.domain.qna;

import com.eduaudit.be.domain.user.User;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

@Entity
@Table(name = "student_qna")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class StudentQna {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private Long courseId;
    private Long lectureId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private QnaTargetType targetType = QnaTargetType.INSTRUCTOR;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private QnaVisibility visibility = QnaVisibility.PUBLIC;

    @Column(nullable = false)
    @Builder.Default
    private boolean resolved = false;

    @Column(nullable = false)
    private String title;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(columnDefinition = "bytea")
    @Basic(fetch = FetchType.LAZY)
    private byte[] attachmentData;

    private String attachmentFileName;

    private String attachmentContentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answered_by_user_id")
    private User answeredByUser;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String answerContent;

    private LocalDateTime answeredAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public void updateTitle(String title) {
        this.title = title;
    }

    public void updateContent(String content) {
        this.content = content;
    }

    public void updateCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public void updateLectureId(Long lectureId) {
        this.lectureId = lectureId;
    }

    public void updateTargetType(QnaTargetType targetType) {
        this.targetType = targetType;
    }

    public void updateVisibility(QnaVisibility visibility) {
        this.visibility = visibility;
    }

    public void updateResolved(boolean resolved) {
        this.resolved = resolved;
    }

    public void replaceAttachment(byte[] data, String fileName, String contentType) {
        this.attachmentData = data;
        this.attachmentFileName = fileName;
        this.attachmentContentType = contentType;
    }

    public void removeAttachment() {
        this.attachmentData = null;
        this.attachmentFileName = null;
        this.attachmentContentType = null;
    }

    public void answer(User instructor, String answerContent) {
        this.answeredByUser = instructor;
        this.answerContent = answerContent;
        this.answeredAt = LocalDateTime.now();
    }

    public void answerByAi(String answerContent) {
        this.answeredByUser = null;
        this.answerContent = answerContent;
        this.answeredAt = LocalDateTime.now();
    }

    public void clearAnswer() {
        this.answeredByUser = null;
        this.answerContent = null;
        this.answeredAt = null;
    }
}
