package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentQnaListResponse;
import com.eduaudit.be.api.student.dto.StudentQnaResolvedResponse;
import com.eduaudit.be.api.student.dto.StudentQnaUpsertResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.enrollment.EnrollmentRepository;
import com.eduaudit.be.domain.enrollment.EnrollmentStatus;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.qna.QnaTargetType;
import com.eduaudit.be.domain.qna.QnaVisibility;
import com.eduaudit.be.domain.qna.StudentQna;
import com.eduaudit.be.domain.qna.StudentQnaRepository;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.service.qna.QnaAiAnswerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentQnaService {

    private static final long MAX_ATTACHMENT_SIZE = 10L * 1024 * 1024;

    private final StudentQnaRepository studentQnaRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AuditJobRepository auditJobRepository;
    private final QnaAiAnswerService qnaAiAnswerService;

    public StudentQnaListResponse list(Long userId, int page, int size, Long courseId) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(1, Math.min(size, 50));
        User user = getUser(userId);

        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<StudentQna> result = courseId == null
                ? studentQnaRepository.findByUser(user, pageable)
                : studentQnaRepository.findByUserAndCourseId(user, courseId, pageable);

        List<StudentQnaListResponse.Item> items = result.getContent().stream()
                .map(this::toListItem)
                .toList();

        return new StudentQnaListResponse(
                items,
                new StudentQnaListResponse.Pagination(
                        result.getNumber(),
                        result.getSize(),
                        result.getTotalElements(),
                        result.getTotalPages()
                )
        );
    }

    @Transactional
    public StudentQnaUpsertResponse create(
            Long userId,
            String title,
            String content,
            Long courseId,
            Long lectureId,
            String targetType,
            String visibility,
            MultipartFile attachment
    ) {
        String normalizedTitle = normalizeRequiredText(title, "title은 필수입니다.");
        String normalizedContent = normalizeRequiredText(content, "content는 필수입니다.");
        Long validatedCourseId = requireApprovedEnrollment(userId, courseId);
        validateLectureBelongsToCourse(lectureId, validatedCourseId);

        User user = getUser(userId);
        AttachmentPayload attachmentPayload = readAttachment(attachment);
        QnaTargetType resolvedTargetType = normalizeTargetType(targetType);
        QnaVisibility resolvedVisibility = normalizeVisibility(visibility);

        StudentQna qna = StudentQna.builder()
                .user(user)
                .courseId(validatedCourseId)
                .lectureId(lectureId)
                .targetType(resolvedTargetType)
                .visibility(resolvedVisibility)
                .resolved(false)
                .title(normalizedTitle)
                .content(normalizedContent)
                .attachmentData(attachmentPayload.data())
                .attachmentFileName(attachmentPayload.fileName())
                .attachmentContentType(attachmentPayload.contentType())
                .build();

        applyTargetSideEffects(qna, resolvedTargetType);
        StudentQna saved = studentQnaRepository.save(qna);
        return toUpsertResponse(saved);
    }

    @Transactional
    public StudentQnaUpsertResponse update(
            Long userId,
            Long qnaId,
            String title,
            String content,
            Long courseId,
            Long lectureId,
            String targetType,
            String visibility,
            MultipartFile attachment,
            boolean removeAttachment
    ) {
        if (removeAttachment && attachment != null && !attachment.isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "첨부파일 업로드와 삭제를 동시에 요청할 수 없습니다.");
        }

        StudentQna qna = getOwnQna(userId, qnaId);

        if (title != null) {
            qna.updateTitle(normalizeRequiredText(title, "title은 비워둘 수 없습니다."));
        }
        if (content != null) {
            qna.updateContent(normalizeRequiredText(content, "content는 비워둘 수 없습니다."));
        }

        Long nextCourseId = qna.getCourseId();
        if (courseId != null) {
            nextCourseId = requireApprovedEnrollment(userId, courseId);
            qna.updateCourseId(nextCourseId);
        }

        if (lectureId != null) {
            validateLectureBelongsToCourse(lectureId, nextCourseId);
            qna.updateLectureId(lectureId);
        }

        QnaTargetType nextTargetType = qna.getTargetType();
        if (targetType != null) {
            nextTargetType = normalizeTargetType(targetType);
            qna.updateTargetType(nextTargetType);
        }

        if (visibility != null) {
            qna.updateVisibility(normalizeVisibility(visibility));
        }

        if (removeAttachment) {
            qna.removeAttachment();
        } else if (attachment != null && !attachment.isEmpty()) {
            AttachmentPayload payload = readAttachment(attachment);
            qna.replaceAttachment(payload.data(), payload.fileName(), payload.contentType());
        }

        applyTargetSideEffects(qna, nextTargetType);
        return toUpsertResponse(studentQnaRepository.save(qna));
    }

    public AttachmentDownload getAttachment(Long userId, Long qnaId) {
        StudentQna qna = getOwnQna(userId, qnaId);
        byte[] data = qna.getAttachmentData();
        if (data == null || data.length == 0) {
            throw new AppException(ErrorCode.QNA_ATTACHMENT_NOT_FOUND);
        }

        String fileName = nonBlank(qna.getAttachmentFileName(), "qna-" + qnaId + "-attachment.bin");
        String contentType = nonBlank(qna.getAttachmentContentType(), "application/octet-stream");
        return new AttachmentDownload(data, fileName, contentType);
    }

    @Transactional
    public StudentQnaResolvedResponse updateResolved(Long userId, Long qnaId, boolean resolved) {
        StudentQna qna = getOwnQna(userId, qnaId);

        if (qna.getTargetType() != QnaTargetType.INSTRUCTOR) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "강사 답변 대상 질문만 해결 상태를 변경할 수 있습니다.");
        }
        if (resolved && !hasAnswer(qna)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "답변이 등록된 질문만 해결완료 처리할 수 있습니다.");
        }

        qna.updateResolved(resolved);
        StudentQna saved = studentQnaRepository.save(qna);
        return new StudentQnaResolvedResponse(saved.getId(), saved.isResolved(), saved.getUpdatedAt());
    }

    private void applyTargetSideEffects(StudentQna qna, QnaTargetType targetType) {
        if (targetType == QnaTargetType.AI) {
            String courseTheme = buildCourseTheme(qna.getCourseId());
            String aiAnswer = qnaAiAnswerService.generateAnswer(qna.getTitle(), qna.getContent(), courseTheme);
            qna.answerByAi(aiAnswer);
            qna.updateResolved(true);
            return;
        }

        if (qna.getAnsweredByUser() == null) {
            qna.clearAnswer();
        }
        qna.updateResolved(false);
    }

    private String buildCourseTheme(Long courseId) {
        if (courseId == null) {
            return "강좌 테마 정보 없음";
        }

        Course course = courseRepository.findById(courseId).orElse(null);
        if (course == null) {
            return "강좌 테마 정보 없음";
        }

        String courseName = nonBlank(course.getName(), "미정");
        String objectives = course.getLearningObjectivesList().stream()
                .limit(8)
                .collect(java.util.stream.Collectors.joining(", "));

        if (!StringUtils.hasText(objectives)) {
            objectives = nonBlank(course.getLearningObjectives(), "학습 목표 미정");
        }

        return "강좌명: " + courseName + "\n"
                + "학습목표: " + objectives;
    }

    private StudentQnaListResponse.Item toListItem(StudentQna qna) {
        boolean hasAttachment = hasAttachment(qna);
        return new StudentQnaListResponse.Item(
                qna.getId(),
                qna.getCourseId(),
                qna.getLectureId(),
                qna.getTargetType().name(),
                qna.getVisibility().name(),
                qna.isResolved(),
                qna.getTitle(),
                qna.getContent(),
                hasAttachment,
                hasAttachment ? qna.getAttachmentFileName() : null,
                qna.getAnswerContent(),
                resolveAnsweredByName(qna),
                qna.getAnsweredAt(),
                qna.getCreatedAt(),
                qna.getUpdatedAt()
        );
    }

    private StudentQnaUpsertResponse toUpsertResponse(StudentQna qna) {
        boolean hasAttachment = hasAttachment(qna);
        return new StudentQnaUpsertResponse(
                qna.getId(),
                qna.getCourseId(),
                qna.getLectureId(),
                qna.getTargetType().name(),
                qna.getVisibility().name(),
                qna.isResolved(),
                qna.getTitle(),
                qna.getContent(),
                hasAttachment,
                hasAttachment ? qna.getAttachmentFileName() : null,
                hasAttachment ? qna.getAttachmentContentType() : null,
                qna.getAnswerContent(),
                resolveAnsweredByName(qna),
                qna.getAnsweredAt(),
                qna.getCreatedAt(),
                qna.getUpdatedAt()
        );
    }

    private AttachmentPayload readAttachment(MultipartFile attachment) {
        if (attachment == null || attachment.isEmpty()) {
            return AttachmentPayload.empty();
        }
        if (attachment.getSize() > MAX_ATTACHMENT_SIZE) {
            throw new AppException(ErrorCode.FILE_TOO_LARGE, "Q&A 첨부파일 크기가 10MB를 초과했습니다.");
        }
        try {
            byte[] data = attachment.getBytes();
            if (data.length == 0) {
                throw new AppException(ErrorCode.INVALID_FILE_TYPE, "첨부파일이 비어 있습니다.");
            }
            String fileName = normalizeFileName(attachment.getOriginalFilename());
            String contentType = nonBlank(attachment.getContentType(), "application/octet-stream");
            return new AttachmentPayload(data, fileName, contentType);
        } catch (IOException e) {
            throw new AppException(ErrorCode.FILE_PROCESSING_ERROR, "첨부파일 처리 중 오류가 발생했습니다.");
        }
    }

    private String normalizeRequiredText(String value, String message) {
        if (value == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, message);
        }
        String normalized = value.trim();
        if (normalized.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, message);
        }
        return normalized;
    }

    private Long requireApprovedEnrollment(Long userId, Long courseId) {
        if (courseId == null || courseId <= 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "courseId는 1 이상의 정수여야 합니다.");
        }
        if (!enrollmentRepository.existsByStudentIdAndCourseIdAndStatus(userId, courseId, EnrollmentStatus.APPROVED)) {
            throw new AppException(ErrorCode.COURSE_ACCESS_DENIED);
        }
        return courseId;
    }

    private void validateLectureBelongsToCourse(Long lectureId, Long courseId) {
        if (lectureId == null) {
            return;
        }
        if (lectureId <= 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "lectureId는 1 이상의 정수여야 합니다.");
        }
        AuditJob lecture = auditJobRepository.findById(lectureId)
                .orElseThrow(() -> new AppException(ErrorCode.LECTURE_NOT_FOUND));

        if (courseId == null || !courseId.equals(lecture.getCourseId())) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "선택한 강의는 과목에 속해야 합니다.");
        }
    }

    private QnaTargetType normalizeTargetType(String value) {
        if (value == null || value.isBlank()) {
            return QnaTargetType.INSTRUCTOR;
        }
        try {
            return QnaTargetType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "targetType은 AI 또는 INSTRUCTOR여야 합니다.");
        }
    }

    private QnaVisibility normalizeVisibility(String value) {
        if (value == null || value.isBlank()) {
            return QnaVisibility.PUBLIC;
        }
        try {
            return QnaVisibility.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "visibility는 PUBLIC 또는 PRIVATE여야 합니다.");
        }
    }

    private StudentQna getOwnQna(Long userId, Long qnaId) {
        StudentQna qna = studentQnaRepository.findById(qnaId)
                .orElseThrow(() -> new AppException(ErrorCode.QNA_NOT_FOUND));
        if (!qna.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.QNA_ACCESS_DENIED);
        }
        return qna;
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private boolean hasAttachment(StudentQna qna) {
        byte[] data = qna.getAttachmentData();
        return data != null && data.length > 0;
    }

    private String normalizeFileName(String originalFileName) {
        String defaultFileName = "attachment.bin";
        if (originalFileName == null || originalFileName.isBlank()) {
            return defaultFileName;
        }
        String normalized = originalFileName.replace("\\", "/");
        int slashIndex = normalized.lastIndexOf('/');
        String name = slashIndex >= 0 ? normalized.substring(slashIndex + 1) : normalized;
        if (name.isBlank()) {
            return defaultFileName;
        }
        return name;
    }

    private String nonBlank(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }

    private String resolveAnsweredByName(StudentQna qna) {
        if (qna.getAnsweredByUser() != null) {
            return qna.getAnsweredByUser().getName();
        }
        if (qna.getAnswerContent() != null && !qna.getAnswerContent().isBlank()) {
            return "AI";
        }
        return null;
    }

    private boolean hasAnswer(StudentQna qna) {
        String answer = qna.getAnswerContent();
        return answer != null && !answer.isBlank();
    }

    public record AttachmentDownload(byte[] data, String fileName, String contentType) {
    }

    private record AttachmentPayload(byte[] data, String fileName, String contentType) {
        private static AttachmentPayload empty() {
            return new AttachmentPayload(null, null, null);
        }
    }
}
