package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.AdminLoginRequest;
import com.eduaudit.be.api.auth.dto.AuthResponse;
import com.eduaudit.be.api.auth.dto.UserResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.common.logging.SecurityAuditLogger;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import com.eduaudit.be.security.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final SecurityAuditLogger securityAuditLogger;

    @Transactional
    public AuthResponse login(AdminLoginRequest req) {
        try {
            User user = userRepository.findByEmail(req.email())
                    .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS));

            if (user.getRole() != UserRole.ADMIN) {
                throw new AppException(ErrorCode.ADMIN_ONLY_LOGIN);
            }
            if (!passwordEncoder.matches(req.password(), user.getPassword())) {
                throw new AppException(ErrorCode.INVALID_CREDENTIALS);
            }

            AuthResponse response = buildAuthResponse(user);
            securityAuditLogger.logAdminLoginSuccess(
                    user.getEmail(),
                    user.getId(),
                    response.accessToken(),
                    response.refreshToken()
            );
            return response;
        } catch (AppException e) {
            securityAuditLogger.logAdminLoginFailure(req.email(), e.getErrorCode());
            throw e;
        }
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtProvider.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        String refreshToken = jwtProvider.generateRefreshToken(user.getId());
        return new AuthResponse(UserResponse.from(user), accessToken, refreshToken);
    }
}
