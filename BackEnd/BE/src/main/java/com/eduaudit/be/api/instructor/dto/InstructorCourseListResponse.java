package com.eduaudit.be.api.instructor.dto;

import java.util.List;

public record InstructorCourseListResponse(
        List<InstructorCourseResponse> items
) {
}
