package com.eduaudit.be.api.instructor.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

public record InstructorRecentPostsResponse(
        List<Item> items
) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            Long postId,
            String title,
            InstructorPostStatusType status,
            LocalDateTime createdAt,
            Integer alignmentScore
    ) {
    }
}
