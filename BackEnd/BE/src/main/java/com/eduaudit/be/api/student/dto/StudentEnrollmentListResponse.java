package com.eduaudit.be.api.student.dto;

import java.util.List;

public record StudentEnrollmentListResponse(
        List<StudentEnrollmentResponse> items
) {
}
