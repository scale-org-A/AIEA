package com.eduaudit.be.api.admin.dto;

import com.eduaudit.be.api.job.dto.PaginationInfo;

import java.util.List;

public record AuthAuditLogListResponse(
        List<AuthAuditLogItem> logs,
        PaginationInfo pagination
) {
}
