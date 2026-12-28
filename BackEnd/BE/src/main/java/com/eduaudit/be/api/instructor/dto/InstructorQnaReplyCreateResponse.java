package com.eduaudit.be.api.instructor.dto;

import java.time.LocalDateTime;

public record InstructorQnaReplyCreateResponse(
        Long replyId,
        Long qnaId,
        Long instructorId,
        String instructorName,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
