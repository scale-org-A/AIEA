package com.eduaudit.be.api.admin.dto;

public record TeacherApprovalActionResponse(
        Long teacherId,
        String approvalStatus,
        String message
) {}
