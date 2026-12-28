package com.eduaudit.be.api.student.dto;

import java.util.List;

public record StudentCourseListResponse(
        List<StudentCourseSummary> courses,
        Pagination pagination
) {
    public record StudentCourseSummary(
            Long courseId,
            String title,
            String instructorName,
            String thumbnailUrl,
            int progress
    ) {
    }

    public record Pagination(
            int page,
            int size,
            long total,
            int totalPages
    ) {
    }
}
