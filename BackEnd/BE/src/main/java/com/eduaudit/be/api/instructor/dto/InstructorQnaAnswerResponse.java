package com.eduaudit.be.api.instructor.dto;

import java.time.LocalDateTime;

public record InstructorQnaAnswerResponse(
        Long qnaId,
        String answerContent,
        String answeredByName,
        LocalDateTime answeredAt,
        LocalDateTime updatedAt
) {
}
