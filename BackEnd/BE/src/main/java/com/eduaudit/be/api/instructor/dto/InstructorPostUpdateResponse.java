package com.eduaudit.be.api.instructor.dto;

import java.util.List;
import java.time.LocalDateTime;

public record InstructorPostUpdateResponse(
        Long postId,
        String title,
        String content,
        Long courseId,
        List<String> learningObjectives,
        LocalDateTime updatedAt
) {
}
