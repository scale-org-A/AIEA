package com.eduaudit.be.service.alignment;

import java.util.List;

public record LearningObjectiveAlignmentResult(
        AnalysisState analysisState,
        String analysisMessage,
        String analyzerType,
        Integer overallAlignment,
        Integer overallGapRate,
        String compliance,
        List<ObjectiveScore> objectiveScores,
        List<String> missingObjectives,
        List<String> recommendations,
        String summary
) {

    public enum AnalysisState {
        READY,
        NO_OBJECTIVES,
        NO_STT,
        TEXT_TOO_SHORT
    }

    public record ObjectiveScore(
            String objective,
            boolean matched,
            int score,
            int keywordScore,
            int similarityScore,
            String evidence,
            List<String> matchedKeywords
    ) {
    }
}
