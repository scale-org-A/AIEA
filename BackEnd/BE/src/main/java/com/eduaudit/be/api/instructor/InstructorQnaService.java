package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorQnaAnswerResponse;
import com.eduaudit.be.api.instructor.dto.InstructorQnaListResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.qna.QnaTargetType;
import com.eduaudit.be.domain.qna.StudentQna;
import com.eduaudit.be.domain.qna.StudentQnaRepository;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstructorQnaService {

    private final StudentQnaRepository studentQnaRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;

    public InstructorQnaListResponse list(
            Long instructorUserId,
            int page,
            int size,
            Long courseId,
            Boolean resolved
    ) {
        User instructor = getUser(instructorUserId);
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 50));
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        List<Long> ownCourseIds = courseRepository.findByInstructorOrderByCreatedAtDesc(instructor)
                .stream()
                .map(Course::getId)
                .toList();

        if (ownCourseIds.isEmpty()) {
            return new InstructorQnaListResponse(
                    List.of(),
                    new InstructorQnaListResponse.Pagination(safePage, safeSize, 0, 0)
            );
        }

        Page<StudentQna> result = findByFilter(ownCourseIds, courseId, resolved, pageable);
        List<InstructorQnaListResponse.Item> items = result.getContent().stream()
                .map(this::toListItem)
                .toList();

        return new InstructorQnaListResponse(
                items,
                new InstructorQnaListResponse.Pagination(
                        result.getNumber(),
                        result.getSize(),
                        result.getTotalElements(),
                        result.getTotalPages()
                )
        );
    }

    @Transactional
    public InstructorQnaAnswerResponse answer(Long instructorUserId, Long qnaId, String answerContent) {
        User instructor = getUser(instructorUserId);
        StudentQna qna = getOwnCourseQna(instructor, qnaId);

        if (qna.getTargetType() != QnaTargetType.INSTRUCTOR) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "강사 답변 대상 질문만 답변할 수 있습니다.");
        }

        String normalizedAnswer = normalizeRequiredText(answerContent, "답글 내용은 비워둘 수 없습니다.");
        qna.answer(instructor, normalizedAnswer);
        StudentQna saved = studentQnaRepository.save(qna);

        return new InstructorQnaAnswerResponse(
                saved.getId(),
                saved.getAnswerContent(),
                saved.getAnsweredByUser() != null ? saved.getAnsweredByUser().getName() : null,
                saved.getAnsweredAt(),
                saved.getUpdatedAt()
        );
    }

    public AttachmentDownload getAttachment(Long instructorUserId, Long qnaId) {
        User instructor = getUser(instructorUserId);
        StudentQna qna = getOwnCourseQna(instructor, qnaId);

        byte[] data = qna.getAttachmentData();
        if (data == null || data.length == 0) {
            throw new AppException(ErrorCode.QNA_ATTACHMENT_NOT_FOUND);
        }

        String fileName = nonBlank(qna.getAttachmentFileName(), "qna-" + qnaId + "-attachment.bin");
        String contentType = nonBlank(qna.getAttachmentContentType(), "application/octet-stream");
        return new AttachmentDownload(data, fileName, contentType);
    }

    private Page<StudentQna> findByFilter(
            List<Long> ownCourseIds,
            Long courseId,
            Boolean resolved,
            PageRequest pageable
    ) {
        if (courseId != null) {
            if (courseId <= 0) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "courseId는 1 이상의 정수여야 합니다.");
            }
            if (!ownCourseIds.contains(courseId)) {
                throw new AppException(ErrorCode.COURSE_ACCESS_DENIED);
            }
            return resolved == null
                    ? studentQnaRepository.findByCourseId(courseId, pageable)
                    : studentQnaRepository.findByCourseIdAndResolved(courseId, resolved, pageable);
        }

        return resolved == null
                ? studentQnaRepository.findByCourseIdIn(ownCourseIds, pageable)
                : studentQnaRepository.findByCourseIdInAndResolved(ownCourseIds, resolved, pageable);
    }

    private InstructorQnaListResponse.Item toListItem(StudentQna qna) {
        byte[] attachmentData = qna.getAttachmentData();
        boolean hasAttachment = attachmentData != null && attachmentData.length > 0;
        return new InstructorQnaListResponse.Item(
                qna.getId(),
                qna.getCourseId(),
                qna.getLectureId(),
                qna.getTargetType().name(),
                qna.getVisibility().name(),
                qna.isResolved(),
                qna.getUser().getId(),
                qna.getUser().getName(),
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

    private StudentQna getOwnCourseQna(User instructor, Long qnaId) {
        StudentQna qna = studentQnaRepository.findById(qnaId)
                .orElseThrow(() -> new AppException(ErrorCode.QNA_NOT_FOUND));

        Long courseId = qna.getCourseId();
        if (courseId == null || courseRepository.findByIdAndInstructor(courseId, instructor).isEmpty()) {
            throw new AppException(ErrorCode.QNA_ACCESS_DENIED);
        }
        return qna;
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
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

    public record AttachmentDownload(byte[] data, String fileName, String contentType) {
    }
}
