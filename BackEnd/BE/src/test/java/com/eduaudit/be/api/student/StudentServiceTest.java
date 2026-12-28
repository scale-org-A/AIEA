package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentCourseListResponse;
import com.eduaudit.be.api.student.dto.StudentCoursePostsResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.enrollment.Enrollment;
import com.eduaudit.be.domain.enrollment.EnrollmentRepository;
import com.eduaudit.be.domain.enrollment.EnrollmentStatus;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.job.JobStatus;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private AuditJobRepository auditJobRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private StudentService studentService;

    @Test
    void getCoursesIncludesApprovedCourseEvenWhenNoLectures() {
        User instructor = buildUser(21L, "instructor@test.com", "강사1", UserRole.INSTRUCTOR);
        Course course = Course.builder()
                .id(31L)
                .courseCode("AB12CD34")
                .name("자료구조")
                .instructor(instructor)
                .learningObjectives("목표")
                .build();
        Enrollment enrollment = Enrollment.builder()
                .id(101L)
                .course(course)
                .student(buildUser(11L, "student@test.com", "학생", UserRole.STUDENT))
                .status(EnrollmentStatus.APPROVED)
                .build();

        when(enrollmentRepository.findByStudentIdAndStatusOrderByCreatedAtDesc(11L, EnrollmentStatus.APPROVED))
                .thenReturn(List.of(enrollment));
        when(auditJobRepository.findByCourseIdIn(eq(Set.of(31L)), any(Sort.class))).thenReturn(List.of());

        StudentCourseListResponse response = studentService.getCourses(11L, 0, 20);

        assertThat(response.courses()).hasSize(1);
        StudentCourseListResponse.StudentCourseSummary item = response.courses().get(0);
        assertThat(item.courseId()).isEqualTo(31L);
        assertThat(item.title()).isEqualTo("강좌 31 - 자료구조");
        assertThat(item.instructorName()).isEqualTo("강사1");
        assertThat(item.progress()).isEqualTo(0);
    }

    @Test
    void getCoursePostsReturnsEmptyPostsWhenCourseHasNoLectures() {
        User instructor = buildUser(21L, "instructor@test.com", "강사1", UserRole.INSTRUCTOR);
        Course course = Course.builder()
                .id(31L)
                .courseCode("AB12CD34")
                .name("자료구조")
                .instructor(instructor)
                .learningObjectives("목표")
                .build();

        when(enrollmentRepository.existsByStudentIdAndCourseIdAndStatus(11L, 31L, EnrollmentStatus.APPROVED))
                .thenReturn(true);
        when(courseRepository.findById(31L)).thenReturn(Optional.of(course));
        when(auditJobRepository.findByCourseIdOrderByCreatedAtDesc(31L)).thenReturn(List.of());

        StudentCoursePostsResponse response = studentService.getCoursePosts(11L, 31L);

        assertThat(response.courseId()).isEqualTo(31L);
        assertThat(response.courseTitle()).isEqualTo("강좌 31 - 자료구조");
        assertThat(response.posts()).isEmpty();
    }

    @Test
    void getCoursePostsThrowsWhenEnrollmentNotApproved() {
        when(enrollmentRepository.existsByStudentIdAndCourseIdAndStatus(11L, 31L, EnrollmentStatus.APPROVED))
                .thenReturn(false);

        assertThatThrownBy(() -> studentService.getCoursePosts(11L, 31L))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.COURSE_ACCESS_DENIED);
    }

    @Test
    void getCoursesUsesLatestLectureTitleWhenLecturesExist() {
        User instructor = buildUser(21L, "instructor@test.com", "강사1", UserRole.INSTRUCTOR);
        Course course = Course.builder()
                .id(31L)
                .courseCode("AB12CD34")
                .name("자료구조")
                .instructor(instructor)
                .learningObjectives("목표")
                .build();
        Enrollment enrollment = Enrollment.builder()
                .id(101L)
                .course(course)
                .student(buildUser(11L, "student@test.com", "학생", UserRole.STUDENT))
                .status(EnrollmentStatus.APPROVED)
                .build();
        AuditJob job = AuditJob.builder()
                .id(501L)
                .jobId("job-1")
                .courseId(31L)
                .title("1주차 - 배열")
                .status(JobStatus.COMPLETED)
                .user(instructor)
                .build();

        when(enrollmentRepository.findByStudentIdAndStatusOrderByCreatedAtDesc(11L, EnrollmentStatus.APPROVED))
                .thenReturn(List.of(enrollment));
        when(auditJobRepository.findByCourseIdIn(eq(Set.of(31L)), any(Sort.class))).thenReturn(List.of(job));

        StudentCourseListResponse response = studentService.getCourses(11L, 0, 20);

        assertThat(response.courses()).hasSize(1);
        assertThat(response.courses().get(0).title()).isEqualTo("강좌 31 - 1주차 - 배열");
        assertThat(response.courses().get(0).progress()).isEqualTo(100);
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
