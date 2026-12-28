package com.eduaudit.be.api.student.dto;

import jakarta.validation.constraints.NotNull;

public record StudentQnaResolvedRequest(
        @NotNull Boolean resolved
) {
}
