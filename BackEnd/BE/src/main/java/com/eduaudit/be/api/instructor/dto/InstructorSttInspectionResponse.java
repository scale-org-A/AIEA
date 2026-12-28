package com.eduaudit.be.api.instructor.dto;

import java.util.List;

public record InstructorSttInspectionResponse(
        Integer gapRate,
        String lecturePrompt,
        String compliance,
        Integer overallScore,
        Integer overallAlignment,
        String analysisState,
        String analysisMessage,
        List<ChecklistItem> checklist,
        List<String> missingTopics,
        List<String> recommendations,
        String summary,
        DebugInfo debug
) {
    public record ChecklistItem(
            String topic,
            boolean found,
            String evidence,
            int score,
            int keywordScore,
            int similarityScore,
            List<String> matchedKeywords
    ) {}

    public record DebugInfo(
            String guidelineContentSnapshot,
            Integer guidelineContentLength,
            String rawAuditResultSnapshot,
            Integer rawAuditResultLength
    ) {}
}
