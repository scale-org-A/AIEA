package com.eduaudit.be.api.instructor.dto;

import jakarta.validation.constraints.NotBlank;

public record InstructorEnrollmentActionRequest(
        @NotBlank String action,
        String reason
) {
}
