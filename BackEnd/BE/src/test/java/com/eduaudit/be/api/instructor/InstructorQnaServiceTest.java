package com.eduaudit.be.api.instructor;

import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.course.Course;
import com.eduaudit.be.domain.course.CourseRepository;
import com.eduaudit.be.domain.qna.QnaTargetType;
import com.eduaudit.be.domain.qna.QnaVisibility;
import com.eduaudit.be.domain.qna.StudentQna;
import com.eduaudit.be.domain.qna.StudentQnaRepository;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InstructorQnaServiceTest {

    @Mock
    private StudentQnaRepository studentQnaRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private InstructorQnaService instructorQnaService;

    @Test
    void answerThrowsWhenQuestionTargetIsAi() {
        User instructor = buildUser(7L, "teacher@test.com", "강사", UserRole.INSTRUCTOR);
        User student = buildUser(8L, "student@test.com", "학생", UserRole.STUDENT);
        Course ownCourse = Course.builder()
                .id(30L)
                .courseCode("AB12CD34")
                .name("자료구조")
                .instructor(instructor)
                .learningObjectives("기초")
                .build();
        StudentQna aiQna = StudentQna.builder()
                .id(55L)
                .user(student)
                .courseId(30L)
                .targetType(QnaTargetType.AI)
                .visibility(QnaVisibility.PUBLIC)
                .resolved(true)
                .title("AI 질문")
                .content("AI로 답변")
                .build();

        when(userRepository.findById(7L)).thenReturn(Optional.of(instructor));
        when(studentQnaRepository.findById(55L)).thenReturn(Optional.of(aiQna));
        when(courseRepository.findByIdAndInstructor(30L, instructor)).thenReturn(Optional.of(ownCourse));

        assertThatThrownBy(() -> instructorQnaService.answer(7L, 55L, "강사 답변"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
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
