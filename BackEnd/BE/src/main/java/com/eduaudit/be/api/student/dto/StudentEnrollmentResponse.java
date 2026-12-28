package com.eduaudit.be.api.student.dto;

import java.time.LocalDateTime;

public record StudentEnrollmentResponse(
        Long enrollmentId,
        Long courseId,
        String courseCode,
        String courseName,
        String instructorName,
        String status,
        String decisionReason,
        LocalDateTime requestedAt,
        LocalDateTime decidedAt
) {
}
