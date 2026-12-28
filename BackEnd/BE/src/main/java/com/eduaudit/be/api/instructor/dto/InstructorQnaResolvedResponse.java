package com.eduaudit.be.api.instructor.dto;

import java.time.LocalDateTime;

public record InstructorQnaResolvedResponse(
        Long qnaId,
        boolean resolved,
        LocalDateTime updatedAt
) {
}
