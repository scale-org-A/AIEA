package com.eduaudit.be.api.instructor.dto;

import java.util.List;
import java.time.LocalDateTime;

public record InstructorPostDetailResponse(
        Long postId,
        String title,
        String content,
        Long courseId,
        List<String> learningObjectives,
        InstructorPostStatusType status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
