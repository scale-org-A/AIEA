package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentQnaResolvedResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.enrollment.EnrollmentRepository;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.qna.QnaTargetType;
import com.eduaudit.be.domain.qna.QnaVisibility;
import com.eduaudit.be.domain.qna.StudentQna;
import com.eduaudit.be.domain.qna.StudentQnaRepository;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import com.eduaudit.be.service.qna.QnaAiAnswerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentQnaServiceTest {

    @Mock
    private StudentQnaRepository studentQnaRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private AuditJobRepository auditJobRepository;
    @Mock
    private QnaAiAnswerService qnaAiAnswerService;

    @InjectMocks
    private StudentQnaService studentQnaService;

    @Test
    void updateResolvedByStudentUpdatesQuestionState() {
        User student = buildUser(8L, "student@test.com", "학생", UserRole.STUDENT);
        StudentQna qna = StudentQna.builder()
                .id(66L)
                .user(student)
                .courseId(30L)
                .targetType(QnaTargetType.INSTRUCTOR)
                .visibility(QnaVisibility.PRIVATE)
                .resolved(false)
                .title("강사 질문")
                .content("강사 답변 요청")
                .answerContent("답변 완료")
                .build();

        when(studentQnaRepository.findById(66L)).thenReturn(Optional.of(qna));
        when(studentQnaRepository.save(any(StudentQna.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StudentQnaResolvedResponse response = studentQnaService.updateResolved(8L, 66L, true);

        assertThat(response.qnaId()).isEqualTo(66L);
        assertThat(response.resolved()).isTrue();
        assertThat(qna.isResolved()).isTrue();
    }

    @Test
    void updateResolvedThrowsWhenAnswerDoesNotExist() {
        User student = buildUser(8L, "student@test.com", "학생", UserRole.STUDENT);
        StudentQna qna = StudentQna.builder()
                .id(66L)
                .user(student)
                .courseId(30L)
                .targetType(QnaTargetType.INSTRUCTOR)
                .visibility(QnaVisibility.PRIVATE)
                .resolved(false)
                .title("강사 질문")
                .content("강사 답변 요청")
                .build();

        when(studentQnaRepository.findById(66L)).thenReturn(Optional.of(qna));

        assertThatThrownBy(() -> studentQnaService.updateResolved(8L, 66L, true))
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
