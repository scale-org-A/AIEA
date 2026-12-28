package com.eduaudit.be.api.student.dto;

import java.time.LocalDateTime;

public record StudentQnaResolvedResponse(
        Long qnaId,
        boolean resolved,
        LocalDateTime updatedAt
) {
}
