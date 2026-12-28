package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentEnrollmentResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.enrollment.Enrollment;
import com.eduaudit.be.domain.enrollment.EnrollmentRepository;
import com.eduaudit.be.domain.enrollment.EnrollmentStatus;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentEnrollmentServiceTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private StudentEnrollmentService studentEnrollmentService;

    @Test
    void createEnrollmentCreatesPendingRequest() {
        User student = buildUser(11L, "student@test.com", "학생", UserRole.STUDENT);
        User instructor = buildUser(21L, "teacher@test.com", "강사", UserRole.INSTRUCTOR);
        Course course = Course.builder()
                .id(31L)
                .courseCode("AB12CD34")
                .name("자료구조")
                .instructor(instructor)
                .learningObjectives("기초")
                .build();

        when(userRepository.findById(11L)).thenReturn(Optional.of(student));
        when(courseRepository.findByCourseCode("AB12CD34")).thenReturn(Optional.of(course));
        when(enrollmentRepository.findByStudentIdAndCourseId(11L, 31L)).thenReturn(Optional.empty());
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(invocation -> {
            Enrollment e = invocation.getArgument(0);
            return Enrollment.builder()
                    .id(101L)
                    .student(e.getStudent())
                    .course(e.getCourse())
                    .status(e.getStatus())
                    .createdAt(LocalDateTime.of(2026, 4, 11, 22, 0))
                    .build();
        });

        StudentEnrollmentResponse response = studentEnrollmentService.createEnrollment(11L, "ab12cd34");

        assertThat(response.enrollmentId()).isEqualTo(101L);
        assertThat(response.courseCode()).isEqualTo("AB12CD34");
        assertThat(response.status()).isEqualTo("PENDING");

        ArgumentCaptor<Enrollment> captor = ArgumentCaptor.forClass(Enrollment.class);
        verify(enrollmentRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(EnrollmentStatus.PENDING);
        assertThat(captor.getValue().getCourse().getId()).isEqualTo(31L);
    }

    @Test
    void createEnrollmentThrowsWhenEnrollmentAlreadyExists() {
        User student = buildUser(11L, "student@test.com", "학생", UserRole.STUDENT);
        User instructor = buildUser(21L, "teacher@test.com", "강사", UserRole.INSTRUCTOR);
        Course course = Course.builder()
                .id(31L)
                .courseCode("AB12CD34")
                .name("자료구조")
                .instructor(instructor)
                .learningObjectives("기초")
                .build();
        Enrollment existing = Enrollment.builder()
                .id(999L)
                .student(student)
                .course(course)
                .status(EnrollmentStatus.PENDING)
                .build();

        when(userRepository.findById(11L)).thenReturn(Optional.of(student));
        when(courseRepository.findByCourseCode("AB12CD34")).thenReturn(Optional.of(course));
        when(enrollmentRepository.findByStudentIdAndCourseId(11L, 31L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> studentEnrollmentService.createEnrollment(11L, "AB12CD34"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.ENROLLMENT_ALREADY_EXISTS);
    }

    private User buildUser(Long id, String email, String name, UserRole role) {
        return User.builder()
                .id(id)
                .email(email)
                .password("encoded")
                .name(name)
                .role(role)
                .approvalStatus(ApprovalStatus.APPROVED)
                .build();
    }
}
