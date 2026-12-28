package com.eduaudit.be.domain.authlog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuthAuditLogRepository extends JpaRepository<AuthAuditLog, Long>, JpaSpecificationExecutor<AuthAuditLog> {
}
