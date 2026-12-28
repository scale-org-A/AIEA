package com.eduaudit.be.api.instructor.dto;

import java.time.LocalDateTime;
import java.util.List;

public record InstructorCourseResponse(
        Long courseId,
        String courseCode,
        String name,
        List<String> learningObjectives,
        LocalDateTime createdAt
) {
}
