package com.eduaudit.be.api.instructor.dto;

import java.time.LocalDateTime;
import java.util.List;

public record InstructorEnrollmentListResponse(
        List<Item> items
) {
    public record Item(
            Long enrollmentId,
            Long studentId,
            String studentName,
            String studentSchool,
            String studentClassInfo,
            String status,
            LocalDateTime requestedAt
    ) {
    }
}
