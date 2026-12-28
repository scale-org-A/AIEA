package com.eduaudit.be.api.student.dto;

import java.time.LocalDateTime;

public record StudentQnaUpsertResponse(
        Long qnaId,
        Long courseId,
        Long lectureId,
        String targetType,
        String visibility,
        boolean resolved,
        String title,
        String content,
        boolean hasAttachment,
        String attachmentFileName,
        String attachmentContentType,
        String answerContent,
        String answeredByName,
        LocalDateTime answeredAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
