package com.eduaudit.be.api.admin.dto;

import com.eduaudit.be.domain.authlog.AuthAuditLog;

import java.time.LocalDateTime;

public record AuthAuditLogItem(
        Long id,
        String eventName,
        String outcome,
        String actorRole,
        Long actorUserId,
        String errorCode,
        String emailHash,
        String clientIp,
        String userAgent,
        String endpoint,
        String requestId,
        LocalDateTime createdAt
) {
    public static AuthAuditLogItem from(AuthAuditLog log) {
        return new AuthAuditLogItem(
                log.getId(),
                log.getEventName(),
                log.getOutcome().name(),
                log.getActorRole() != null ? log.getActorRole().name() : null,
                log.getActorUserId(),
                log.getErrorCode(),
                log.getEmailHash(),
                log.getClientIp(),
                log.getUserAgent(),
                log.getEndpoint(),
                log.getRequestId(),
                log.getCreatedAt()
        );
    }
}
