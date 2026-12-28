package com.eduaudit.be.api.guideline.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record GuidelineRequest(
    @NotBlank String category,
    @NotBlank String title,
    @NotEmpty List<String> requiredTopics,
    List<String> keywords,
    @NotEmpty List<CheckpointDto> checkpoints,
    Integer minimumDurationMinutes,
    Boolean isDefault
) {}
