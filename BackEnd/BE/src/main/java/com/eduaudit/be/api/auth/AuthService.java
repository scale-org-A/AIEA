package com.eduaudit.be.api.auth;

import com.eduaudit.be.api.auth.dto.*;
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
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Set;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final String SCHOOL_LEVEL_ELEMENTARY = "ELEMENTARY";
    private static final String SCHOOL_LEVEL_MIDDLE = "MIDDLE";
    private static final String SCHOOL_LEVEL_HIGH = "HIGH";
    private static final String SCHOOL_LEVEL_UNIVERSITY = "UNIVERSITY";
    private static final Set<String> STUDENT_SCHOOL_LEVELS = Set.of(
            SCHOOL_LEVEL_ELEMENTARY,
            SCHOOL_LEVEL_MIDDLE,
            SCHOOL_LEVEL_HIGH,
            SCHOOL_LEVEL_UNIVERSITY
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final SecurityAuditLogger securityAuditLogger;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        UserRole role = parseRole(req.role());
        if (role == UserRole.ADMIN) {
            throw new AppException(ErrorCode.INVALID_ROLE);
        }
        if (!Boolean.TRUE.equals(req.privacyPolicyAgreed())) {
            throw new AppException(ErrorCode.PRIVACY_POLICY_CONSENT_REQUIRED);
        }

        if (userRepository.existsByEmail(req.email())) {
            throw new AppException(ErrorCode.DUPLICATE_EMAIL);
        }

        String schoolLevel = normalizeSchoolLevel(req.schoolLevel());
        validateRegisterProfile(role, req, schoolLevel);
        boolean isUniversityStudent = role == UserRole.STUDENT && SCHOOL_LEVEL_UNIVERSITY.equals(schoolLevel);

        ApprovalStatus approvalStatus = role == UserRole.INSTRUCTOR
                ? ApprovalStatus.PENDING
                : ApprovalStatus.APPROVED;

        User user = User.builder()
                .email(req.email())
                .password(passwordEncoder.encode(req.password()))
                .name(req.name())
                .role(role)
                .approvalStatus(approvalStatus)
                .school(normalize(req.school()))
                .department(normalize(req.department()))
                .studentGrade(role == UserRole.STUDENT && !isUniversityStudent ? req.studentGrade() : null)
                .studentClass(role == UserRole.STUDENT && !isUniversityStudent ? req.studentClass() : null)
                .studentNumber(role == UserRole.STUDENT && !isUniversityStudent ? req.studentNumber() : null)
                .schoolLevel(role == UserRole.STUDENT ? schoolLevel : null)
                .studentId(role == UserRole.STUDENT && isUniversityStudent ? req.studentId() : null)
                .privacyPolicyAgreedAt(LocalDateTime.now())
                .build();

        user = userRepository.save(user);

        AuthResponse response = buildAuthResponse(user);
        securityAuditLogger.logUserRegisterSuccess(
                user.getRole(),
                user.getEmail(),
                user.getId(),
                response.accessToken(),
                response.refreshToken()
        );
        return response;
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user;
        try {
            user = userRepository.findByEmail(req.email())
                    .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS));

            if (user.getRole() == UserRole.ADMIN) {
                throw new AppException(ErrorCode.ADMIN_ONLY_LOGIN);
            }
            if (!passwordEncoder.matches(req.password(), user.getPassword())) {
                throw new AppException(ErrorCode.INVALID_CREDENTIALS);
            }

            if (user.getRole() == UserRole.INSTRUCTOR) {
                if (user.getApprovalStatus() == ApprovalStatus.PENDING) {
                    throw new AppException(ErrorCode.INSTRUCTOR_PENDING_APPROVAL);
                }
                if (user.getApprovalStatus() == ApprovalStatus.REJECTED) {
                    throw new AppException(ErrorCode.INSTRUCTOR_REJECTED);
                }
            }

            AuthResponse response = buildAuthResponse(user);
            securityAuditLogger.logUserLoginSuccess(
                    user.getRole(),
                    user.getEmail(),
                    user.getId(),
                    response.accessToken(),
                    response.refreshToken()
            );
            return response;
        } catch (AppException e) {
            UserRole role = userRepository.findByEmail(req.email()).map(User::getRole).orElse(null);
            securityAuditLogger.logUserLoginFailure(role, req.email(), e.getErrorCode());
            throw e;
        }
    }

    public TokenResponse refresh(RefreshRequest req) {
        try {
            if (!jwtProvider.isRefreshToken(req.refreshToken())) {
                throw new AppException(ErrorCode.INVALID_REFRESH_TOKEN);
            }
            Long userId = jwtProvider.getUserId(req.refreshToken());
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
            return new TokenResponse(
                    jwtProvider.generateAccessToken(user.getId(), user.getEmail(), user.getRole()),
                    jwtProvider.generateRefreshToken(user.getId())
            );
        } catch (AppException e) {
            if (e.getErrorCode() == ErrorCode.EXPIRED_TOKEN || e.getErrorCode() == ErrorCode.INVALID_TOKEN) {
                throw new AppException(ErrorCode.INVALID_REFRESH_TOKEN);
            }
            throw e;
        }
    }

    public boolean checkEmailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    public EmailCheckResponse checkEmailDuplicate(String email) {
        return new EmailCheckResponse(userRepository.existsByEmail(email));
    }

    @Transactional
    public ResetPasswordResponse resetPassword(ResetPasswordRequest req) {
        User user = userRepository.findByEmail(req.email())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (user.getRole() == UserRole.ADMIN) {
            return ResetPasswordResponse.success();
        }

        user.updatePassword(passwordEncoder.encode(req.newPassword()));
        return ResetPasswordResponse.success();
    }

    @Transactional
    public LogoutResponse logout(String token) {
        if (!StringUtils.hasText(token)) {
            throw new AppException(ErrorCode.INVALID_TOKEN);
        }

        Claims claims = jwtProvider.parseToken(token);
        UserRole role = parseRole(claims.get("role", String.class));
        Long userId = parseUserId(claims.getSubject());
        String email = claims.get("email", String.class);

        boolean blacklisted = tokenBlacklistService.blacklistToken(token);
        if (role == UserRole.ADMIN) {
            if (blacklisted) {
                securityAuditLogger.logAdminLogoutSuccess(email, userId, token);
            } else {
                securityAuditLogger.logAdminLogoutFailure(email, userId, token, "TOKEN_BLACKLIST_FAILED");
            }
            return LogoutResponse.success();
        }

        if (blacklisted) {
            securityAuditLogger.logUserLogoutSuccess(role, userId, email, token);
        } else {
            securityAuditLogger.logUserLogoutFailure(role, userId, email, token, "TOKEN_BLACKLIST_FAILED");
        }
        return LogoutResponse.success();
    }

    private AuthResponse buildAuthResponse(User user) {
        if (user.getRole() == UserRole.INSTRUCTOR && user.getApprovalStatus() != ApprovalStatus.APPROVED) {
            return new AuthResponse(
                    UserResponse.from(user),
                    null,
                    null,
                    "강사 계정은 승인 대기 상태입니다. 관리자 승인 후 로그인할 수 있습니다."
            );
        }

        String accessToken = jwtProvider.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        String refreshToken = jwtProvider.generateRefreshToken(user.getId());
        return new AuthResponse(UserResponse.from(user), accessToken, refreshToken);
    }

    private UserRole parseRole(String role) {
        try {
            return UserRole.valueOf(role.trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            throw new AppException(ErrorCode.INVALID_ROLE);
        }
    }

    private void validateRegisterProfile(UserRole role, RegisterRequest req, String schoolLevel) {
        boolean hasSchool = StringUtils.hasText(req.school());
        boolean hasDepartment = StringUtils.hasText(req.department());
        boolean hasStudentMeta = isPositive(req.studentGrade())
                && isPositive(req.studentClass())
                && isPositive(req.studentNumber());
        boolean hasStudentId = isPositive(req.studentId());

        if (role == UserRole.INSTRUCTOR) {
            if (!hasSchool || !hasDepartment) {
                throw new AppException(ErrorCode.INSTRUCTOR_PROFILE_REQUIRED);
            }
            return;
        }
        if (role == UserRole.STUDENT) {
            if (!hasSchool || !StringUtils.hasText(schoolLevel) || !STUDENT_SCHOOL_LEVELS.contains(schoolLevel)) {
                throw new AppException(ErrorCode.STUDENT_PROFILE_REQUIRED);
            }
            if (SCHOOL_LEVEL_UNIVERSITY.equals(schoolLevel)) {
                if (!hasStudentId) {
                    throw new AppException(ErrorCode.STUDENT_PROFILE_REQUIRED);
                }
                return;
            }
            if (!hasStudentMeta) {
                throw new AppException(ErrorCode.STUDENT_PROFILE_REQUIRED);
            }
        }
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeSchoolLevel(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isPositive(Integer value) {
        return value != null && value > 0;
    }

    private Long parseUserId(String value) {
        try {
            return Long.parseLong(value);
        } catch (Exception e) {
            return null;
        }
    }
}
