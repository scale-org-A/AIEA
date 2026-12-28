package com.eduaudit.be.api.job.dto;

import java.time.LocalDateTime;

public record JobSummary(
    Long postId,
    String jobId,
    String title,
    String status,
    String compliance,
    Integer overallScore,
    LocalDateTime createdAt,
    LocalDateTime completedAt
) {}
