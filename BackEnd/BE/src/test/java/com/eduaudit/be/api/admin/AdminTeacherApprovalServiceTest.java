package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.TeacherApprovalActionResponse;
import com.eduaudit.be.api.admin.dto.TeacherApprovalListResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminTeacherApprovalServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminTeacherApprovalService adminTeacherApprovalService;

    @Test
    void getPendingTeachersReturnsMappedResponse() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 4, 11, 10, 30);
        User pendingTeacher = buildUser(
                10L,
                "teacher@test.com",
                "강사",
                UserRole.INSTRUCTOR,
                ApprovalStatus.PENDING,
                "A학교",
                "컴퓨터공학과",
                createdAt
        );
        when(userRepository.findByRoleAndApprovalStatusOrderByCreatedAtAsc(UserRole.INSTRUCTOR, ApprovalStatus.PENDING))
                .thenReturn(List.of(pendingTeacher));

        TeacherApprovalListResponse response = adminTeacherApprovalService.getPendingTeachers();

        assertThat(response.teachers()).hasSize(1);
        TeacherApprovalListResponse.TeacherApprovalSummary teacher = response.teachers().get(0);
        assertThat(teacher.id()).isEqualTo(10L);
        assertThat(teacher.approvalStatus()).isEqualTo("PENDING");
        assertThat(teacher.createdAt()).isEqualTo(createdAt);
    }

    @Test
    void processTeacherApprovalApproveUpdatesStatus() {
        User teacher = buildUser(
                11L,
                "teacher@test.com",
                "강사",
                UserRole.INSTRUCTOR,
                ApprovalStatus.PENDING,
                "A학교",
                "컴퓨터공학과",
                LocalDateTime.now()
        );
        when(userRepository.findById(11L)).thenReturn(Optional.of(teacher));

        TeacherApprovalActionResponse response = adminTeacherApprovalService.processTeacherApproval(11L, "APPROVE");

        assertThat(teacher.getApprovalStatus()).isEqualTo(ApprovalStatus.APPROVED);
        assertThat(response.approvalStatus()).isEqualTo("APPROVED");
    }

    @Test
    void processTeacherApprovalRejectUpdatesStatus() {
        User teacher = buildUser(
                12L,
                "teacher@test.com",
                "강사",
                UserRole.INSTRUCTOR,
                ApprovalStatus.PENDING,
                "A학교",
                "컴퓨터공학과",
                LocalDateTime.now()
        );
        when(userRepository.findById(12L)).thenReturn(Optional.of(teacher));

        TeacherApprovalActionResponse response = adminTeacherApprovalService.processTeacherApproval(12L, "REJECT");

        assertThat(teacher.getApprovalStatus()).isEqualTo(ApprovalStatus.REJECTED);
        assertThat(response.approvalStatus()).isEqualTo("REJECTED");
    }

    @Test
    void processTeacherApprovalForNonInstructorThrows() {
        User student = buildUser(
                13L,
                "student@test.com",
                "학생",
                UserRole.STUDENT,
                ApprovalStatus.APPROVED,
                null,
                null,
                LocalDateTime.now()
        );
        when(userRepository.findById(13L)).thenReturn(Optional.of(student));

        assertThatThrownBy(() -> adminTeacherApprovalService.processTeacherApproval(13L, "APPROVE"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOT_INSTRUCTOR_ACCOUNT);
    }

    @Test
    void processTeacherApprovalWithInvalidActionThrows() {
        User teacher = buildUser(
                14L,
                "teacher@test.com",
                "강사",
                UserRole.INSTRUCTOR,
                ApprovalStatus.PENDING,
                "A학교",
                "컴퓨터공학과",
                LocalDateTime.now()
        );
        when(userRepository.findById(14L)).thenReturn(Optional.of(teacher));

        assertThatThrownBy(() -> adminTeacherApprovalService.processTeacherApproval(14L, "HOLD"))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_APPROVAL_ACTION);
    }

    private User buildUser(
            Long id,
            String email,
            String name,
            UserRole role,
            ApprovalStatus approvalStatus,
            String school,
            String department,
            LocalDateTime createdAt
    ) {
        return User.builder()
                .id(id)
                .email(email)
                .password("encodedPassword")
                .name(name)
                .role(role)
                .approvalStatus(approvalStatus)
                .school(school)
                .department(department)
                .createdAt(createdAt)
                .updatedAt(createdAt)
                .build();
    }
}
