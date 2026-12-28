package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.AdminLoginRequest;
import com.eduaudit.be.api.auth.dto.AuthResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.common.logging.SecurityAuditLogger;
import com.eduaudit.be.domain.user.ApprovalStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import com.eduaudit.be.security.JwtProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtProvider jwtProvider;
    @Mock
    private SecurityAuditLogger securityAuditLogger;

    @InjectMocks
    private AdminAuthService adminAuthService;

    @Test
    void loginWithAdminReturnsTokens() {
        AdminLoginRequest req = new AdminLoginRequest("admin@test.com", "Passw0rd!");
        when(userRepository.findByEmail(req.email())).thenReturn(Optional.of(User.builder()
                .id(100L)
                .email(req.email())
                .password("encoded")
                .name("관리자")
                .role(UserRole.ADMIN)
                .approvalStatus(ApprovalStatus.APPROVED)
                .build()));
        when(passwordEncoder.matches(req.password(), "encoded")).thenReturn(true);
        when(jwtProvider.generateAccessToken(100L, req.email(), UserRole.ADMIN)).thenReturn("a-token");
        when(jwtProvider.generateRefreshToken(100L)).thenReturn("r-token");

        AuthResponse response = adminAuthService.login(req);

        assertThat(response.user().role()).isEqualTo("ADMIN");
        assertThat(response.accessToken()).isEqualTo("a-token");
        assertThat(response.refreshToken()).isEqualTo("r-token");
        verify(securityAuditLogger).logAdminLoginSuccess(req.email(), 100L, "a-token", "r-token");
    }

    @Test
    void loginWithNonAdminThrows() {
        AdminLoginRequest req = new AdminLoginRequest("student@test.com", "Passw0rd!");
        when(userRepository.findByEmail(req.email())).thenReturn(Optional.of(User.builder()
                .id(1L)
                .email(req.email())
                .password("encoded")
                .name("학생")
                .role(UserRole.STUDENT)
                .approvalStatus(ApprovalStatus.APPROVED)
                .build()));

        assertThatThrownBy(() -> adminAuthService.login(req))
                .isInstanceOf(AppException.class)
                .extracting(e -> ((AppException) e).getErrorCode())
                .isEqualTo(ErrorCode.ADMIN_ONLY_LOGIN);
        verify(securityAuditLogger).logAdminLoginFailure(req.email(), ErrorCode.ADMIN_ONLY_LOGIN);
    }
}
