package com.eduaudit.be.api.instructor.dto;

import java.time.LocalDateTime;
import java.util.List;

public record InstructorQnaListResponse(
        List<Item> items,
        Pagination pagination
) {
    public record Item(
            Long qnaId,
            Long courseId,
            Long lectureId,
            String targetType,
            String visibility,
            boolean resolved,
            Long studentId,
            String studentName,
            String title,
            String content,
            boolean hasAttachment,
            String attachmentFileName,
            String answerContent,
            String answeredByName,
            LocalDateTime answeredAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record Pagination(
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}
