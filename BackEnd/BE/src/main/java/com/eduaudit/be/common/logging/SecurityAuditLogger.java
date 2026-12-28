package com.eduaudit.be.common.logging;

import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.authlog.AuthAuditLog;
import com.eduaudit.be.domain.authlog.AuthAuditLogRepository;
import com.eduaudit.be.domain.authlog.AuthAuditOutcome;
import com.eduaudit.be.domain.user.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

@Slf4j
@Component
@RequiredArgsConstructor
public class SecurityAuditLogger {

    public static final String ADMIN_AUTH_LOGIN_SUCCESS = "ADMIN_AUTH_LOGIN_SUCCESS";
    public static final String ADMIN_AUTH_LOGIN_FAILURE = "ADMIN_AUTH_LOGIN_FAILURE";
    public static final String ADMIN_AUTH_LOGOUT_SUCCESS = "ADMIN_AUTH_LOGOUT_SUCCESS";
    public static final String ADMIN_AUTH_LOGOUT_FAILURE = "ADMIN_AUTH_LOGOUT_FAILURE";

    public static final String AUTH_REGISTER_SUCCESS = "AUTH_REGISTER_SUCCESS";
    public static final String AUTH_REGISTER_FAILURE = "AUTH_REGISTER_FAILURE";
    public static final String AUTH_LOGIN_SUCCESS = "AUTH_LOGIN_SUCCESS";
    public static final String AUTH_LOGIN_FAILURE = "AUTH_LOGIN_FAILURE";
    public static final String AUTH_LOGOUT_SUCCESS = "AUTH_LOGOUT_SUCCESS";
    public static final String AUTH_LOGOUT_FAILURE = "AUTH_LOGOUT_FAILURE";
    public static final String AUTH_UNAUTHORIZED = "AUTH_UNAUTHORIZED";
    public static final String AUTH_FORBIDDEN = "AUTH_FORBIDDEN";
    public static final String AUTH_INVALID_TOKEN = "AUTH_INVALID_TOKEN";
    public static final String AUTH_BLACKLISTED_TOKEN = "AUTH_BLACKLISTED_TOKEN";

    private static final String AUDIT_LOG_TEMPLATE = "security_audit event_name={} outcome={} actor_role={} error_code={} email_hash={} actor_user_id={} access_token_fp={} refresh_token_fp={} client_ip={} user_agent={} endpoint={} request_id={}";

    private final AuthAuditLogRepository authAuditLogRepository;

    public void logAdminLoginSuccess(String email, Long adminId, String accessToken, String refreshToken) {
        logEvent(ADMIN_AUTH_LOGIN_SUCCESS, AuthAuditOutcome.SUCCESS, UserRole.ADMIN, adminId, email, accessToken, refreshToken, null);
    }

    public void logAdminLoginFailure(String email, ErrorCode errorCode) {
        logEvent(ADMIN_AUTH_LOGIN_FAILURE, AuthAuditOutcome.FAILURE, UserRole.ADMIN, null, email, null, null, safeErrorCode(errorCode));
    }

    public void logAdminLogoutSuccess(String email, Long adminId, String token) {
        logEvent(ADMIN_AUTH_LOGOUT_SUCCESS, AuthAuditOutcome.SUCCESS, UserRole.ADMIN, adminId, email, token, null, null);
    }

    public void logAdminLogoutFailure(String email, ErrorCode errorCode, String token) {
        logEvent(ADMIN_AUTH_LOGOUT_FAILURE, AuthAuditOutcome.FAILURE, UserRole.ADMIN, null, email, token, null, safeErrorCode(errorCode));
    }

    public void logAdminLogoutFailure(String email, Long adminId, String token, String errorCode) {
        logEvent(ADMIN_AUTH_LOGOUT_FAILURE, AuthAuditOutcome.FAILURE, UserRole.ADMIN, adminId, email, token, null, errorCode);
    }

    public void logUserRegisterSuccess(UserRole role, String email, Long userId, String accessToken, String refreshToken) {
        logEvent(AUTH_REGISTER_SUCCESS, AuthAuditOutcome.SUCCESS, role, userId, email, accessToken, refreshToken, null);
    }

    public void logUserRegisterFailure(UserRole role, String email, ErrorCode errorCode) {
        logEvent(AUTH_REGISTER_FAILURE, AuthAuditOutcome.FAILURE, role, null, email, null, null, safeErrorCode(errorCode));
    }

    public void logUserLoginSuccess(UserRole role, String email, Long userId, String accessToken, String refreshToken) {
        logEvent(AUTH_LOGIN_SUCCESS, AuthAuditOutcome.SUCCESS, role, userId, email, accessToken, refreshToken, null);
    }

    public void logUserLoginFailure(UserRole role, String email, ErrorCode errorCode) {
        logEvent(AUTH_LOGIN_FAILURE, AuthAuditOutcome.FAILURE, role, null, email, null, null, safeErrorCode(errorCode));
    }

    public void logUserLogoutSuccess(UserRole role, Long userId, String email, String token) {
        logEvent(AUTH_LOGOUT_SUCCESS, AuthAuditOutcome.SUCCESS, role, userId, email, token, null, null);
    }

    public void logUserLogoutFailure(UserRole role, Long userId, String email, String token, String errorCode) {
        logEvent(AUTH_LOGOUT_FAILURE, AuthAuditOutcome.FAILURE, role, userId, email, token, null, errorCode);
    }

    public void logUnauthorizedAccess(String token, String errorCode) {
        logEvent(AUTH_UNAUTHORIZED, AuthAuditOutcome.FAILURE, resolveRoleFromSecurityContext(), null, null, token, null, safeValue(errorCode));
    }

    public void logForbiddenAccess(String token, String errorCode) {
        logEvent(AUTH_FORBIDDEN, AuthAuditOutcome.FAILURE, resolveRoleFromSecurityContext(), null, null, token, null, safeValue(errorCode));
    }

    public void logInvalidTokenAccess(String token, String errorCode) {
        logEvent(AUTH_INVALID_TOKEN, AuthAuditOutcome.FAILURE, resolveRoleFromSecurityContext(), null, null, token, null, safeValue(errorCode));
    }

    public void logBlacklistedTokenAccess(UserRole role, Long userId, String email, String token) {
        logEvent(AUTH_BLACKLISTED_TOKEN, AuthAuditOutcome.FAILURE, role, userId, email, token, null, "BLACKLISTED_TOKEN");
    }

    private void logEvent(
            String eventName,
            AuthAuditOutcome outcome,
            UserRole role,
            Long actorUserId,
            String email,
            String accessToken,
            String refreshToken,
            String errorCode
    ) {
        RequestMeta meta = extractRequestMeta();
        String emailHash = hashEmail(email);
        String accessTokenFp = fingerprint(accessToken);
        String refreshTokenFp = fingerprint(refreshToken);
        String roleName = role != null ? role.name() : "-";
        String safeErrorCode = safeValue(errorCode);
        String userIdValue = safeValue(actorUserId);

        if (outcome == AuthAuditOutcome.SUCCESS) {
            log.info(
                    AUDIT_LOG_TEMPLATE,
                    eventName,
                    outcome.name(),
                    roleName,
                    safeErrorCode,
                    emailHash,
                    userIdValue,
                    accessTokenFp,
                    refreshTokenFp,
                    meta.ip(),
                    meta.userAgent(),
                    meta.endpoint(),
                    meta.requestId()
            );
        } else {
            log.warn(
                    AUDIT_LOG_TEMPLATE,
                    eventName,
                    outcome.name(),
                    roleName,
                    safeErrorCode,
                    emailHash,
                    userIdValue,
                    accessTokenFp,
                    refreshTokenFp,
                    meta.ip(),
                    meta.userAgent(),
                    meta.endpoint(),
                    meta.requestId()
            );
        }

        saveAuditLog(
                eventName,
                outcome,
                role,
                actorUserId,
                emailHash,
                accessTokenFp,
                refreshTokenFp,
                safeErrorCode,
                meta
        );
    }

    private void saveAuditLog(
            String eventName,
            AuthAuditOutcome outcome,
            UserRole role,
            Long actorUserId,
            String emailHash,
            String accessTokenFp,
            String refreshTokenFp,
            String errorCode,
            RequestMeta meta
    ) {
        try {
            AuthAuditLog logEntity = AuthAuditLog.builder()
                    .eventName(eventName)
                    .outcome(outcome)
                    .actorRole(role)
                    .actorUserId(actorUserId)
                    .errorCode(normalizeNullable(errorCode))
                    .emailHash(normalizeNullable(emailHash))
                    .accessTokenFp(normalizeNullable(accessTokenFp))
                    .refreshTokenFp(normalizeNullable(refreshTokenFp))
                    .clientIp(normalizeNullable(meta.ip()))
                    .userAgent(normalizeNullable(meta.userAgent()))
                    .endpoint(normalizeNullable(meta.endpoint()))
                    .requestId(normalizeNullable(meta.requestId()))
                    .build();
            authAuditLogRepository.save(logEntity);
        } catch (Exception e) {
            log.error("Failed to persist security audit log. event_name={}", eventName, e);
        }
    }

    private RequestMeta extractRequestMeta() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null || attributes.getRequest() == null) {
            return RequestMeta.empty();
        }

        HttpServletRequest request = attributes.getRequest();
        Object requestIdAttribute = request.getAttribute("requestId");
        String requestId = firstNonBlank(
                request.getHeader("X-Request-Id"),
                request.getHeader("X-Request-ID"),
                requestIdAttribute != null ? String.valueOf(requestIdAttribute) : null,
                MDC.get("requestId"),
                MDC.get("traceId")
        );

        return new RequestMeta(
                extractClientIp(request),
                safeValue(request.getHeader("User-Agent")),
                safeValue(request.getMethod() + " " + request.getRequestURI()),
                safeValue(requestId)
        );
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwardedFor)) {
            return safeValue(forwardedFor.split(",")[0].trim());
        }
        return safeValue(request.getRemoteAddr());
    }

    private String hashEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return "-";
        }
        return sha256(email.trim().toLowerCase(Locale.ROOT));
    }

    private String fingerprint(String token) {
        if (!StringUtils.hasText(token)) {
            return "-";
        }
        String digest = sha256(token);
        return digest.substring(0, 16);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is not available", e);
        }
    }

    private String safeErrorCode(ErrorCode errorCode) {
        return errorCode != null ? errorCode.name() : "UNKNOWN";
    }

    private String safeValue(Object value) {
        if (value == null) {
            return "-";
        }
        String stringValue = String.valueOf(value).trim();
        return StringUtils.hasText(stringValue) ? stringValue : "-";
    }

    private String normalizeNullable(String value) {
        return StringUtils.hasText(value) && !"-".equals(value) ? value : null;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private UserRole resolveRoleFromSecurityContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) {
            return null;
        }

        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (authority == null || !StringUtils.hasText(authority.getAuthority())) {
                continue;
            }
            String value = authority.getAuthority().trim();
            if (!value.startsWith("ROLE_")) {
                continue;
            }
            try {
                return UserRole.from(value.substring("ROLE_".length()));
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    private record RequestMeta(String ip, String userAgent, String endpoint, String requestId) {
        private static RequestMeta empty() {
            return new RequestMeta("-", "-", "-", "-");
        }
    }
}
