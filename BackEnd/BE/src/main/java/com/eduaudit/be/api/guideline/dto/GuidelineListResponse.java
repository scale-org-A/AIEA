package com.eduaudit.be.api.guideline.dto;

import java.util.List;

public record GuidelineListResponse(List<GuidelineSummary> guidelines) {
    public record GuidelineSummary(Long id, String category, String title, int checkpointCount, Boolean isDefault) {}
}
