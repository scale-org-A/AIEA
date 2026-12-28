package com.eduaudit.be.api.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TeacherApprovalActionRequest(
        @NotNull @Positive Long teacherId,
        @NotBlank String action
) {}
