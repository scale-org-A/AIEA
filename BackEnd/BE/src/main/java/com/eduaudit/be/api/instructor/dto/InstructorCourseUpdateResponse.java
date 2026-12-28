package com.eduaudit.be.api.instructor.dto;

import java.util.List;
import java.time.LocalDateTime;

public record InstructorCourseUpdateResponse(
        Long courseId,
        String name,
        String syllabusText,
        List<String> learningObjectives,
        LocalDateTime updatedAt
) {
}
