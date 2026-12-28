package com.eduaudit.be.api.instructor.dto;

import java.time.LocalDateTime;

public record InstructorEnrollmentActionResponse(
        Long enrollmentId,
        String status,
        String decisionReason,
        LocalDateTime decidedAt,
        LocalDateTime updatedAt
) {
}
