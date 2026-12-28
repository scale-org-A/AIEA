package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentEnrollmentListResponse;
import com.eduaudit.be.api.student.dto.StudentEnrollmentResponse;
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
public class StudentEnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    @Transactional
    public StudentEnrollmentResponse createEnrollment(Long studentUserId, String courseCode) {
        String normalizedCourseCode = normalizeCourseCode(courseCode);
        User student = getUser(studentUserId);
        Course course = courseRepository.findByCourseCode(normalizedCourseCode)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_CODE_NOT_FOUND));

        if (enrollmentRepository.findByStudentIdAndCourseId(studentUserId, course.getId()).isPresent()) {
            throw new AppException(ErrorCode.ENROLLMENT_ALREADY_EXISTS);
        }

        Enrollment enrollment = enrollmentRepository.save(Enrollment.builder()
                .student(student)
                .course(course)
                .status(EnrollmentStatus.PENDING)
                .build());

        return toResponse(enrollment);
    }

    public StudentEnrollmentListResponse listEnrollments(Long studentUserId) {
        getUser(studentUserId);
        List<StudentEnrollmentResponse> items = enrollmentRepository.findByStudentIdOrderByCreatedAtDesc(studentUserId)
                .stream()
                .map(this::toResponse)
                .toList();
        return new StudentEnrollmentListResponse(items);
    }

    private StudentEnrollmentResponse toResponse(Enrollment enrollment) {
        Course course = enrollment.getCourse();
        String instructorName = course.getInstructor() != null ? course.getInstructor().getName() : "담당 강사";

        return new StudentEnrollmentResponse(
                enrollment.getId(),
                course.getId(),
                course.getCourseCode(),
                course.getName(),
                instructorName,
                enrollment.getStatus().name(),
                enrollment.getDecisionReason(),
                enrollment.getCreatedAt(),
                enrollment.getDecidedAt()
        );
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private String normalizeCourseCode(String courseCode) {
        if (courseCode == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "courseCode는 필수입니다.");
        }
        String normalized = courseCode.trim().toUpperCase(Locale.ROOT);
        if (normalized.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "courseCode는 필수입니다.");
        }
        if (normalized.length() != 8) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "courseCode는 8자리여야 합니다.");
        }
        return normalized;
    }
}
