package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.AuthAuditLogListResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.authlog.AuthAuditOutcome;
import com.eduaudit.be.domain.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Locale;

@RestController
@RequestMapping("/api/admin/auth-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuthLogController {

    private final AdminAuthLogService adminAuthLogService;

    @GetMapping
    public ResponseEntity<ApiResponse<AuthAuditLogListResponse>> getAuthLogs(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String outcome,
            @RequestParam(required = false) String eventName,
            @RequestParam(required = false) String requestId,
            @RequestParam(required = false) String endpoint,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UserRole parsedRole = parseRole(role);
        AuthAuditOutcome parsedOutcome = parseOutcome(outcome);
        AuthAuditLogListResponse response = adminAuthLogService.getAuthLogs(
                parsedRole,
                parsedOutcome,
                eventName,
                requestId,
                endpoint,
                from,
                to,
                page,
                size
        );
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    private UserRole parseRole(String role) {
        if (!StringUtils.hasText(role)) {
            return null;
        }
        try {
            return UserRole.from(role);
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.VALIDATION_ERROR);
        }
    }

    private AuthAuditOutcome parseOutcome(String outcome) {
        if (!StringUtils.hasText(outcome)) {
            return null;
        }
        try {
            return AuthAuditOutcome.valueOf(outcome.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new AppException(ErrorCode.VALIDATION_ERROR);
        }
    }
}
