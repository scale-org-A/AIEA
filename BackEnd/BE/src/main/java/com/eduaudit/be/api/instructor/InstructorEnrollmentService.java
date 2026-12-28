package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorEnrollmentActionResponse;
import com.eduaudit.be.api.instructor.dto.InstructorEnrollmentListResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.enrollment.Enrollment;
import com.eduaudit.be.domain.enrollment.EnrollmentRepository;
import com.eduaudit.be.domain.enrollment.EnrollmentStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstructorEnrollmentService {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public InstructorEnrollmentListResponse listPending(Long instructorUserId, Long courseId) {
        Course course = getOwnCourse(instructorUserId, courseId);
        List<InstructorEnrollmentListResponse.Item> items = enrollmentRepository
                .findByCourseIdAndStatusOrderByCreatedAtAsc(course.getId(), EnrollmentStatus.PENDING)
                .stream()
                .map(this::toPendingItem)
                .toList();
        return new InstructorEnrollmentListResponse(items);
    }

    @Transactional
    public InstructorEnrollmentActionResponse decide(
            Long instructorUserId,
            Long courseId,
            Long enrollmentId,
            String action,
            String reason
    ) {
        getOwnCourse(instructorUserId, courseId);
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        if (!enrollment.getCourse().getId().equals(courseId)) {
            throw new AppException(ErrorCode.ENROLLMENT_NOT_FOUND);
        }
        if (enrollment.getStatus() != EnrollmentStatus.PENDING) {
            throw new AppException(ErrorCode.ENROLLMENT_ALREADY_DECIDED);
        }

        String normalizedAction = normalizeAction(action);
        String normalizedReason = normalizeOptionalReason(reason);
        if ("APPROVE".equals(normalizedAction)) {
            enrollment.approve(normalizedReason);
        } else {
            enrollment.reject(normalizedReason);
        }

        Enrollment saved = enrollmentRepository.save(enrollment);
        return new InstructorEnrollmentActionResponse(
                saved.getId(),
                saved.getStatus().name(),
                saved.getDecisionReason(),
                saved.getDecidedAt(),
                saved.getUpdatedAt()
        );
    }

    private Course getOwnCourse(Long instructorUserId, Long courseId) {
        if (courseId == null || courseId <= 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "courseId는 1 이상의 정수여야 합니다.");
        }
        User instructor = userRepository.findById(instructorUserId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        return courseRepository.findByIdAndInstructor(courseId, instructor)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_ACCESS_DENIED));
    }

    private InstructorEnrollmentListResponse.Item toPendingItem(Enrollment enrollment) {
        User student = enrollment.getStudent();
        String classInfo = formatClassInfo(student);
        return new InstructorEnrollmentListResponse.Item(
                enrollment.getId(),
                student.getId(),
                student.getName(),
                student.getSchool(),
                classInfo,
                enrollment.getStatus().name(),
                enrollment.getCreatedAt()
        );
    }

    private String normalizeAction(String action) {
        if (action == null) {
            throw new AppException(ErrorCode.INVALID_APPROVAL_ACTION);
        }
        String normalized = action.trim().toUpperCase(Locale.ROOT);
        if (!"APPROVE".equals(normalized) && !"REJECT".equals(normalized)) {
            throw new AppException(ErrorCode.INVALID_APPROVAL_ACTION);
        }
        return normalized;
    }

    private String normalizeOptionalReason(String reason) {
        if (reason == null) {
            return null;
        }
        String normalized = reason.trim();
        return normalized.isBlank() ? null : normalized;
    }

    private String formatClassInfo(User student) {
        Integer grade = student.getStudentGrade();
        Integer classNo = student.getStudentClass();
        Integer number = student.getStudentNumber();
        if (grade == null || classNo == null || number == null) {
            return null;
        }
        return grade + "학년 " + classNo + "반 " + number + "번";
    }
}
