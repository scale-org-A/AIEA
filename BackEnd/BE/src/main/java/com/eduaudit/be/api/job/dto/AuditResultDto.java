package com.eduaudit.be.api.job.dto;

import java.util.List;

public record AuditResultDto(
    String compliance,
    int overallScore,
    List<AuditChecklistItem> checklist,
    List<String> missingTopics,
    List<String> recommendations,
    String summary
) {}
