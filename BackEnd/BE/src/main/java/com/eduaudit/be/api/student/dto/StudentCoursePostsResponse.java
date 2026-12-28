package com.eduaudit.be.api.student.dto;

import java.time.LocalDateTime;
import java.util.List;

public record StudentCoursePostsResponse(
        Long courseId,
        String courseTitle,
        List<PostSummary> posts
) {
    public record PostSummary(
            Long postId,
            String title,
            String content,
            String status,
            String videoUrl,
            LocalDateTime createdAt
    ) {
    }
}
