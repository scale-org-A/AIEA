package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.AuthAuditLogItem;
import com.eduaudit.be.api.admin.dto.AuthAuditLogListResponse;
import com.eduaudit.be.api.job.dto.PaginationInfo;
import com.eduaudit.be.domain.authlog.AuthAuditLog;
import com.eduaudit.be.domain.authlog.AuthAuditLogRepository;
import com.eduaudit.be.domain.authlog.AuthAuditOutcome;
import com.eduaudit.be.domain.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAuthLogService {

    private final AuthAuditLogRepository authAuditLogRepository;

    public AuthAuditLogListResponse getAuthLogs(
            UserRole role,
            AuthAuditOutcome outcome,
            String eventName,
            String requestId,
            String endpoint,
            LocalDateTime from,
            LocalDateTime to,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Specification<AuthAuditLog> specification = buildSpecification(role, outcome, eventName, requestId, endpoint, from, to);
        Page<AuthAuditLog> result = authAuditLogRepository.findAll(specification, pageable);

        return new AuthAuditLogListResponse(
                result.getContent().stream().map(AuthAuditLogItem::from).toList(),
                new PaginationInfo(result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages())
        );
    }

    private Specification<AuthAuditLog> buildSpecification(
            UserRole role,
            AuthAuditOutcome outcome,
            String eventName,
            String requestId,
            String endpoint,
            LocalDateTime from,
            LocalDateTime to
    ) {
        Specification<AuthAuditLog> specification = (root, query, cb) -> cb.conjunction();

        if (role != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("actorRole"), role));
        }
        if (outcome != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("outcome"), outcome));
        }
        if (StringUtils.hasText(eventName)) {
            String normalized = eventName.trim().toUpperCase(Locale.ROOT);
            specification = specification.and((root, query, cb) -> cb.equal(root.get("eventName"), normalized));
        }
        if (StringUtils.hasText(requestId)) {
            String normalized = requestId.trim();
            specification = specification.and((root, query, cb) -> cb.like(root.get("requestId"), "%" + normalized + "%"));
        }
        if (StringUtils.hasText(endpoint)) {
            String normalized = endpoint.trim();
            specification = specification.and((root, query, cb) -> cb.like(root.get("endpoint"), "%" + normalized + "%"));
        }
        if (from != null) {
            specification = specification.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), from));
        }
        if (to != null) {
            specification = specification.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), to));
        }

        return specification;
    }
}
