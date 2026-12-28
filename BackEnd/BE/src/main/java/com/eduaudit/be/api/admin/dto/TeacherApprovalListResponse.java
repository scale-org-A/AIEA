package com.eduaudit.be.api.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TeacherApprovalListResponse(List<TeacherApprovalSummary> teachers) {
    public record TeacherApprovalSummary(
            Long id,
            String email,
            String name,
            String school,
            String department,
            String approvalStatus,
            LocalDateTime createdAt
    ) {}
}
