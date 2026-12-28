package com.eduaudit.be.api.instructor.dto;

public record InstructorPostCreateResponse(
        Long postId,
        String analysisJobId,
        InstructorPostStatusType status,
        String statusUrl
) {
}
