package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorCourseResponse;
import com.eduaudit.be.api.instructor.dto.InstructorCourseUpdateRequest;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.enrollment.EnrollmentRepository;
import com.eduaudit.be.domain.job.AuditJobRepository;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InstructorCourseServiceTest {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private AuditJobRepository auditJobRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private InstructorCourseService instructorCourseService;

    @Test
    void createCourseRejectsMissingSyllabusFile() {
        User instructor = buildInstructor(7L);
        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));

        assertThatThrownBy(() -> instructorCourseService.createCourse(
                7L, "자료구조", null, null
        ))
                .isInstanceOf(AppException.class)
                .extracting(
                        e -> ((AppException) e).getErrorCode(),
                        Throwable::getMessage
                )
                .containsExactly(ErrorCode.VALIDATION_ERROR, "syllabusFile은 필수입니다.");

        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void createCourseStoresCourseWithoutParsingObjectives() {
        User instructor = buildInstructor(7L);
        MockMultipartFile syllabusFile = new MockMultipartFile(
                "syllabusFile",
                "syllabus.pdf",
                "application/pdf",
                """
                        %PDF-1.4
                        1 0 obj
                        << /Length 72 >>
                        stream
                        BT
                        /F1 12 Tf
                        <FEFFD559C2B5BAA9D45C> Tj
                        ET
                        endstream
                        endobj
                        """.getBytes(StandardCharsets.ISO_8859_1)
        );

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));
        when(courseRepository.existsByCourseCode(anyString())).thenReturn(false);
        when(courseRepository.save(any(Course.class))).thenAnswer(invocation -> {
            Course saved = invocation.getArgument(0);
            return savedCourse(saved, 101L);
        });

        ArgumentCaptor<Course> courseCaptor = ArgumentCaptor.forClass(Course.class);

        InstructorCourseResponse response = instructorCourseService.createCourse(
                7L, "자료구조", syllabusFile, "교과 개요"
        );

        assertThat(response.courseCode()).matches("^[A-Z0-9]{8}$");
        assertThat(response.name()).isEqualTo("자료구조");
        assertThat(response.learningObjectives()).isEmpty();

        verify(courseRepository).save(courseCaptor.capture());
        assertThat(courseCaptor.getValue().getCourseCode()).matches("^[A-Z0-9]{8}$");
        assertThat(courseCaptor.getValue().getSyllabusText()).isEqualTo("교과 개요");
        assertThat(courseCaptor.getValue().getLearningObjectives()).isBlank();
    }

    @Test
    void createCourseFailsWhenCodeGenerationKeepsColliding() {
        User instructor = buildInstructor(7L);
        MockMultipartFile syllabusFile = new MockMultipartFile(
                "syllabusFile",
                "syllabus.pdf",
                "application/pdf",
                "학습목표: 데이터 처리".getBytes()
        );

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));
        when(courseRepository.existsByCourseCode(anyString())).thenReturn(true);

        assertThatThrownBy(() -> instructorCourseService.createCourse(
                7L, "자료구조", syllabusFile, null
        ))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);

        verify(courseRepository, times(30)).existsByCourseCode(anyString());
        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void createCourseRejectsNonPdfSyllabusFile() {
        User instructor = buildInstructor(7L);
        MockMultipartFile syllabusFile = new MockMultipartFile(
                "syllabusFile",
                "syllabus.png",
                "image/png",
                "학습목표: 데이터 처리".getBytes()
        );

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));

        assertThatThrownBy(() -> instructorCourseService.createCourse(
                7L, "자료구조", syllabusFile, null
        ))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_FILE_TYPE);

        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void createCourseReturnsValidationErrorWhenDatabaseRejectsSave() {
        User instructor = buildInstructor(7L);
        MockMultipartFile syllabusFile = new MockMultipartFile(
                "syllabusFile",
                "syllabus.pdf",
                "application/pdf",
                "%PDF-1.4".getBytes(StandardCharsets.ISO_8859_1)
        );

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));
        when(courseRepository.existsByCourseCode(anyString())).thenReturn(false);
        when(courseRepository.save(any(Course.class)))
                .thenThrow(new DataIntegrityViolationException("not-null violation"));

        assertThatThrownBy(() -> instructorCourseService.createCourse(
                7L, "자료구조", syllabusFile, null
        ))
                .isInstanceOf(AppException.class)
                .extracting(
                        e -> ((AppException) e).getErrorCode(),
                        Throwable::getMessage
                )
                .containsExactly(
                        ErrorCode.VALIDATION_ERROR,
                        "과목 정보를 저장할 수 없습니다. 데이터베이스 제약 조건을 확인해주세요."
                );

        verify(courseRepository).save(any(Course.class));
    }

    @Test
    void createCourseAllowsPngInDemoMode() {
        ReflectionTestUtils.setField(instructorCourseService, "demoMode", true);
        User instructor = buildInstructor(7L);
        MockMultipartFile syllabusFile = new MockMultipartFile(
                "syllabusFile",
                "syllabus.png",
                "image/png",
                "학습목표: 데모 업로드 검증".getBytes(StandardCharsets.UTF_8)
        );

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));
        when(courseRepository.existsByCourseCode(anyString())).thenReturn(false);
        when(courseRepository.save(any(Course.class))).thenAnswer(invocation -> {
            Course saved = invocation.getArgument(0);
            return savedCourse(saved, 104L);
        });

        InstructorCourseResponse response = instructorCourseService.createCourse(
                7L, "자료구조", syllabusFile, null
        );

        assertThat(response.courseCode()).matches("^[A-Z0-9]{8}$");
        assertThat(response.learningObjectives()).isEmpty();
        verify(courseRepository).save(any(Course.class));
    }

    @Test
    void updateCourseRejectsNonOwner() {
        User actor = buildInstructor(7L);
        when(userRepository.findById(7L)).thenReturn(Optional.of(actor));
        when(courseRepository.findByIdAndInstructor(55L, actor)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> instructorCourseService.updateCourse(
                7L,
                55L,
                new InstructorCourseUpdateRequest("새 과목명", "개요")
        ))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.COURSE_ACCESS_DENIED);

        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void updateCourseRejectsBlankName() {
        User instructor = buildInstructor(7L);
        Course ownCourse = Course.builder()
                .id(55L)
                .courseCode("AB12CD34")
                .name("기존 과목")
                .instructor(instructor)
                .learningObjectives("")
                .build();

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));
        when(courseRepository.findByIdAndInstructor(55L, instructor)).thenReturn(Optional.of(ownCourse));

        assertThatThrownBy(() -> instructorCourseService.updateCourse(
                7L,
                55L,
                new InstructorCourseUpdateRequest("   ", "수정 개요")
        ))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);

        verify(courseRepository, never()).save(any(Course.class));
    }

    @Test
    void deleteCourseBlockedWhenRelatedAuditJobsExist() {
        User instructor = buildInstructor(7L);
        Course ownCourse = Course.builder()
                .id(55L)
                .courseCode("AB12CD34")
                .name("기존 과목")
                .instructor(instructor)
                .learningObjectives("")
                .build();

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));
        when(courseRepository.findByIdAndInstructor(55L, instructor)).thenReturn(Optional.of(ownCourse));
        when(auditJobRepository.existsByCourseId(55L)).thenReturn(true);

        assertThatThrownBy(() -> instructorCourseService.deleteCourse(7L, 55L))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);

        verify(enrollmentRepository, never()).deleteByCourseId(55L);
        verify(courseRepository, never()).delete(any(Course.class));
    }

    @Test
    void deleteCourseDeletesRelatedEnrollmentsFirst() {
        User instructor = buildInstructor(7L);
        Course ownCourse = Course.builder()
                .id(55L)
                .courseCode("AB12CD34")
                .name("기존 과목")
                .instructor(instructor)
                .learningObjectives("")
                .build();

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));
        when(courseRepository.findByIdAndInstructor(55L, instructor)).thenReturn(Optional.of(ownCourse));
        when(auditJobRepository.existsByCourseId(55L)).thenReturn(false);
        when(enrollmentRepository.deleteByCourseId(55L)).thenReturn(3L);

        instructorCourseService.deleteCourse(7L, 55L);

        verify(enrollmentRepository).deleteByCourseId(55L);
        verify(courseRepository).delete(ownCourse);
    }

    private User buildInstructor(Long id) {
        return User.builder()
                .id(id)
                .email("instructor@test.com")
                .password("encoded")
                .name("강사")
                .role(UserRole.INSTRUCTOR)
                .approvalStatus(ApprovalStatus.APPROVED)
                .build();
    }

    private Course savedCourse(Course saved, Long id) {
        return Course.builder()
                .id(id)
                .courseCode(saved.getCourseCode())
                .name(saved.getName())
                .instructor(saved.getInstructor())
                .syllabusData(saved.getSyllabusData())
                .syllabusOriginalFileName(saved.getSyllabusOriginalFileName())
                .syllabusContentType(saved.getSyllabusContentType())
                .syllabusText(saved.getSyllabusText())
                .learningObjectives(saved.getLearningObjectives())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
