package com.eduaudit.be.api.instructor.dto;

import java.util.List;

public record InstructorPostUpdateRequest(
        String title,
        String content,
        Long courseId,
        List<String> learningObjectives
) {
}
