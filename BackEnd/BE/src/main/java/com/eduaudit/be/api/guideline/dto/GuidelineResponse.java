package com.eduaudit.be.api.guideline.dto;

import java.util.List;

public record GuidelineResponse(
    Long id,
    String category,
    String title,
    List<String> requiredTopics,
    List<String> keywords,
    List<CheckpointDto> checkpoints,
    Integer minimumDurationMinutes,
    Boolean isDefault
) {}
