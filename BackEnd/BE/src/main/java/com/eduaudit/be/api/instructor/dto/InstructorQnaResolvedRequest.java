package com.eduaudit.be.api.instructor.dto;

import jakarta.validation.constraints.NotNull;

public record InstructorQnaResolvedRequest(
        @NotNull Boolean resolved
) {
}
