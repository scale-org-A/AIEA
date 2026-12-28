package com.eduaudit.be.api.student.dto;

import jakarta.validation.constraints.NotBlank;

public record StudentEnrollmentCreateRequest(
        @NotBlank String courseCode
) {
}
