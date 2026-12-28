package com.eduaudit.be.api.instructor.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record InstructorPostStatusResponse(
        Long postId,
        InstructorPostStatusType status,
        Integer alignmentScore,
        Integer gapRate,
        LocalDateTime completedAt
) {
}
