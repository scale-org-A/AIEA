package com.eduaudit.be.api.instructor.dto;

import java.util.List;

public record InstructorCourseUpdateRequest(
        String name,
        String syllabusText,
        List<String> learningObjectives
) {
    public InstructorCourseUpdateRequest(String name, String syllabusText) {
        this(name, syllabusText, null);
    }
}
