package com.eduaudit.be.api.auth;

import com.eduaudit.be.api.auth.dto.AuthResponse;
import com.eduaudit.be.api.auth.dto.EmailCheckResponse;
import com.eduaudit.be.api.auth.dto.LoginRequest;
import com.eduaudit.be.api.auth.dto.RegisterRequest;
import com.eduaudit.be.api.auth.dto.ResetPasswordRequest;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.common.logging.SecurityAuditLogger;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import com.eduaudit.be.security.JwtProvider;
import com.eduaudit.be.security.TokenBlacklistService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtProvider jwtProvider;
    @Mock
    private TokenBlacklistService tokenBlacklistService;
    @Mock
    private SecurityAuditLogger securityAuditLogger;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerStudentReturnsAuthenticatedResponse() {
        RegisterRequest req = new RegisterRequest(
                "student@test.com",
                "Passw0rd!",
                "학생",
                "STUDENT",
                "A고등학교",
                null,
                2,
                3,
                14,
                "HIGH",
                null,
                true
        );

        when(userRepository.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(buildUser(
                1L,
                req.email(),
                "encodedPassword",
                req.name(),
                UserRole.STUDENT,
                ApprovalStatus.APPROVED,
                req.school(),
                null,
                req.studentGrade(),
                req.studentClass(),
                req.studentNumber(),
                req.schoolLevel(),
                null,
                LocalDateTime.of(2026, 4, 12, 10, 0)
        ));
        when(jwtProvider.generateAccessToken(1L, req.email(), UserRole.STUDENT)).thenReturn("access-token");
        when(jwtProvider.generateRefreshToken(1L)).thenReturn("refresh-token");

        AuthResponse response = authService.register(req);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.message()).isNull();
        assertThat(response.user().role()).isEqualTo("STUDENT");
        assertThat(response.user().approvalStatus()).isEqualTo("APPROVED");
        assertThat(response.user().school()).isEqualTo("A고등학교");
        assertThat(response.user().studentGrade()).isEqualTo(2);
        assertThat(response.user().studentClass()).isEqualTo(3);
        assertThat(response.user().studentNumber()).isEqualTo(14);
        assertThat(response.user().schoolLevel()).isEqualTo("HIGH");
        assertThat(response.user().studentId()).isNull();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getApprovalStatus()).isEqualTo(ApprovalStatus.APPROVED);
        assertThat(captor.getValue().getSchool()).isEqualTo("A고등학교");
        assertThat(captor.getValue().getStudentGrade()).isEqualTo(2);
        assertThat(captor.getValue().getStudentClass()).isEqualTo(3);
        assertThat(captor.getValue().getStudentNumber()).isEqualTo(14);
        assertThat(captor.getValue().getSchoolLevel()).isEqualTo("HIGH");
        assertThat(captor.getValue().getStudentId()).isNull();
        assertThat(captor.getValue().getPrivacyPolicyAgreedAt()).isNotNull();
    }

    @Test
    void registerUniversityStudentStoresStudentIdOnly() {
        RegisterRequest req = new RegisterRequest(
                "college@test.com",
                "Passw0rd!",
                "대학생",
                "STUDENT",
                "A대학교",
                null,
                null,
                null,
                null,
                "UNIVERSITY",
                20261234,
                true
        );

        when(userRepository.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(buildUser(
                11L,
                req.email(),
                "encodedPassword",
                req.name(),
                UserRole.STUDENT,
                ApprovalStatus.APPROVED,
                req.school(),
                null,
                null,
                null,
                null,
                req.schoolLevel(),
                req.studentId(),
                LocalDateTime.of(2026, 4, 12, 12, 0)
        ));
        when(jwtProvider.generateAccessToken(11L, req.email(), UserRole.STUDENT)).thenReturn("access-token");
        when(jwtProvider.generateRefreshToken(11L)).thenReturn("refresh-token");

        AuthResponse response = authService.register(req);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.user().schoolLevel()).isEqualTo("UNIVERSITY");
        assertThat(response.user().studentId()).isEqualTo(20261234);
        assertThat(response.user().studentGrade()).isNull();
        assertThat(response.user().studentClass()).isNull();
        assertThat(response.user().studentNumber()).isNull();
    }

    @Test
    void registerInstructorReturnsPendingWithoutTokens() {
        RegisterRequest req = new RegisterRequest(
                "teacher@test.com",
                "Passw0rd!",
                "강사",
                "INSTRUCTOR",
                "A학교",
                "컴퓨터공학과",
                null,
                null,
                null,
                null,
                null,
                true
        );

        when(userRepository.existsByEmail(req.email())).thenReturn(false);
        when(passwordEncoder.encode(req.password())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(buildUser(
                2L,
                req.email(),
                "encodedPassword",
                req.name(),
                UserRole.INSTRUCTOR,
                ApprovalStatus.PENDING,
                req.school(),
                req.department(),
                null,
                null,
                null,
                null,
                null,
                LocalDateTime.of(2026, 4, 12, 11, 0)
        ));

        AuthResponse response = authService.register(req);

        assertThat(response.accessToken()).isNull();
        assertThat(response.refreshToken()).isNull();
        assertThat(response.message()).contains("승인 대기");
        assertThat(response.user().role()).isEqualTo("INSTRUCTOR");
        assertThat(response.user().approvalStatus()).isEqualTo("PENDING");
        verify(jwtProvider, never()).generateAccessToken(any(), any(), any());
    }

    @Test
    void registerInstructorWithoutSchoolOrDepartmentThrows() {
        RegisterRequest req = new RegisterRequest(
                "teacher@test.com",
                "Passw0rd!",
                "강사",
                "INSTRUCTOR",
                "",
                null,
                null,
                null,
                null,
                null,
                null,
                true
        );

        when(userRepository.existsByEmail(req.email())).thenReturn(false);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.INSTRUCTOR_PROFILE_REQUIRED);
    }

    @Test
    void registerStudentWithoutSchoolOrStudentInfoThrows() {
        RegisterRequest req = new RegisterRequest(
                "student@test.com",
                "Passw0rd!",
                "학생",
                "STUDENT",
                "",
                null,
                null,
                null,
                null,
                "HIGH",
                null,
                true
        );

        when(userRepository.existsByEmail(req.email())).thenReturn(false);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.STUDENT_PROFILE_REQUIRED);
    }

    @Test
    void registerWithoutPrivacyPolicyConsentThrows() {
        RegisterRequest req = new RegisterRequest(
                "student@test.com",
                "Passw0rd!",
                "학생",
                "STUDENT",
                "A고등학교",
                null,
                2,
                3,
                14,
                "HIGH",
                null,
                false
        );

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.PRIVACY_POLICY_CONSENT_REQUIRED);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerAdminRoleThrows() {
        RegisterRequest req = new RegisterRequest(
                "admin@test.com",
                "Passw0rd!",
                "관리자",
                "ADMIN",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                true
        );

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_ROLE);
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginPendingInstructorThrows() {
        LoginRequest req = new LoginRequest("teacher@test.com", "Passw0rd!");
        User pendingInstructor = buildUser(
                3L,
                req.email(),
                "encodedPassword",
                "강사",
                UserRole.INSTRUCTOR,
                ApprovalStatus.PENDING,
                "A학교",
                "컴퓨터공학과",
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(userRepository.findByEmail(req.email())).thenReturn(Optional.of(pendingInstructor));
        when(passwordEncoder.matches(req.password(), pendingInstructor.getPassword())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.INSTRUCTOR_PENDING_APPROVAL);
    }

    @Test
    void loginRejectedInstructorThrows() {
        LoginRequest req = new LoginRequest("teacher@test.com", "Passw0rd!");
        User rejectedInstructor = buildUser(
                4L,
                req.email(),
                "encodedPassword",
                "강사",
                UserRole.INSTRUCTOR,
                ApprovalStatus.REJECTED,
                "A학교",
                "컴퓨터공학과",
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(userRepository.findByEmail(req.email())).thenReturn(Optional.of(rejectedInstructor));
        when(passwordEncoder.matches(req.password(), rejectedInstructor.getPassword())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.INSTRUCTOR_REJECTED);
    }

    @Test
    void loginAdminViaUserEndpointThrows() {
        LoginRequest req = new LoginRequest("admin@test.com", "Passw0rd!");
        User admin = buildUser(
                5L,
                req.email(),
                "encodedPassword",
                "관리자",
                UserRole.ADMIN,
                ApprovalStatus.APPROVED,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(userRepository.findByEmail(req.email())).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.ADMIN_ONLY_LOGIN);
    }

    @Test
    void checkEmailDuplicateReturnsExistsFlag() {
        when(userRepository.existsByEmail("dup@test.com")).thenReturn(true);

        EmailCheckResponse response = authService.checkEmailDuplicate("dup@test.com");

        assertThat(response.exists()).isTrue();
    }

    @Test
    void logoutAdminSuccessWritesAuditLog() {
        String token = "admin-access-token";
        Claims claims = mock(Claims.class);
        when(jwtProvider.parseToken(token)).thenReturn(claims);
        when(claims.get("role", String.class)).thenReturn("ADMIN");
        when(claims.getSubject()).thenReturn("99");
        when(claims.get("email", String.class)).thenReturn("admin@test.com");
        when(tokenBlacklistService.blacklistToken(token)).thenReturn(true);

        authService.logout(token);

        verify(securityAuditLogger).logAdminLogoutSuccess("admin@test.com", 99L, token);
        verify(securityAuditLogger, never())
                .logAdminLogoutFailure(any(), any(), any(), any());
    }

    @Test
    void logoutAdminFailureWritesAuditLog() {
        String token = "admin-access-token";
        Claims claims = mock(Claims.class);
        when(jwtProvider.parseToken(token)).thenReturn(claims);
        when(claims.get("role", String.class)).thenReturn("ADMIN");
        when(claims.getSubject()).thenReturn("99");
        when(claims.get("email", String.class)).thenReturn("admin@test.com");
        when(tokenBlacklistService.blacklistToken(token)).thenReturn(false);

        authService.logout(token);

        verify(securityAuditLogger).logAdminLogoutFailure(
                "admin@test.com",
                99L,
                token,
                "TOKEN_BLACKLIST_FAILED"
        );
        verify(securityAuditLogger, never())
                .logAdminLogoutSuccess(any(), any(), any());
    }

    @Test
    void logoutStudentSuccessWritesAuditLog() {
        String token = "student-access-token";
        Claims claims = mock(Claims.class);
        when(jwtProvider.parseToken(token)).thenReturn(claims);
        when(claims.get("role", String.class)).thenReturn("STUDENT");
        when(claims.getSubject()).thenReturn("33");
        when(claims.get("email", String.class)).thenReturn("student@test.com");
        when(tokenBlacklistService.blacklistToken(token)).thenReturn(true);

        authService.logout(token);

        verify(securityAuditLogger).logUserLogoutSuccess(UserRole.STUDENT, 33L, "student@test.com", token);
        verify(securityAuditLogger, never())
                .logUserLogoutFailure(any(), any(), any(), any(), any());
    }

    @Test
    void resetPasswordUpdatesNonAdminUserPassword() {
        ResetPasswordRequest req = new ResetPasswordRequest("student@test.com", "N3wPassw0rd!");
        User student = buildUser(
                6L,
                req.email(),
                "old-encoded-password",
                "학생",
                UserRole.STUDENT,
                ApprovalStatus.APPROVED,
                "A고등학교",
                null,
                2,
                3,
                1,
                "HIGH",
                null,
                LocalDateTime.of(2026, 4, 12, 12, 0)
        );
        when(userRepository.findByEmail(req.email())).thenReturn(Optional.of(student));
        when(passwordEncoder.encode(req.newPassword())).thenReturn("new-encoded-password");

        authService.resetPassword(req);

        assertThat(student.getPassword()).isEqualTo("new-encoded-password");
        verify(passwordEncoder).encode(req.newPassword());
    }

    @Test
    void resetPasswordDoesNotUpdateAdminPassword() {
        ResetPasswordRequest req = new ResetPasswordRequest("admin@test.com", "N3wPassw0rd!");
        User admin = buildUser(
                7L,
                req.email(),
                "old-admin-password",
                "관리자",
                UserRole.ADMIN,
                ApprovalStatus.APPROVED,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
        when(userRepository.findByEmail(req.email())).thenReturn(Optional.of(admin));

        authService.resetPassword(req);

        assertThat(admin.getPassword()).isEqualTo("old-admin-password");
        verify(passwordEncoder, never()).encode(any());
    }

    private User buildUser(
            Long id,
            String email,
            String password,
            String name,
            UserRole role,
            ApprovalStatus approvalStatus,
            String school,
            String department,
            Integer studentGrade,
            Integer studentClass,
            Integer studentNumber,
            String schoolLevel,
            Integer studentId,
            LocalDateTime privacyPolicyAgreedAt
    ) {
        return User.builder()
                .id(id)
                .email(email)
                .password(password)
                .name(name)
                .role(role)
                .approvalStatus(approvalStatus)
                .school(school)
                .department(department)
                .studentGrade(studentGrade)
                .studentClass(studentClass)
                .studentNumber(studentNumber)
                .schoolLevel(schoolLevel)
                .studentId(studentId)
                .privacyPolicyAgreedAt(privacyPolicyAgreedAt)
                .build();
    }
}
