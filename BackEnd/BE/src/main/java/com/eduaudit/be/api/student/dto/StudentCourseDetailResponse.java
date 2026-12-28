package com.eduaudit.be.api.student.dto;

import java.util.List;

public record StudentCourseDetailResponse(
        Long courseId,
        String title,
        List<LectureSummary> lectures
) {
    public record LectureSummary(
            Long lectureId,
            String title,
            int durationSec
    ) {
    }
}
