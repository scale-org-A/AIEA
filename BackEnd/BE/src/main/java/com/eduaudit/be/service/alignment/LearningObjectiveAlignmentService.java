package com.eduaudit.be.service.alignment;

import com.eduaudit.be.domain.course.Course;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LearningObjectiveAlignmentService {

    private final KeywordTfidfLearningObjectiveAlignmentAnalyzer learningObjectiveAlignmentAnalyzer;
    private final ObjectMapper objectMapper;

    public LearningObjectiveAlignmentResult analyze(Course course, String transcript) {
        List<String> objectives = course != null ? course.getLearningObjectivesList() : List.of();
        return learningObjectiveAlignmentAnalyzer.analyze(objectives, transcript);
    }

    public String toAuditResultJson(LearningObjectiveAlignmentResult result) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("analysisState", result.analysisState().name());
        root.put("analysisMessage", result.analysisMessage());
        root.put("analyzerType", result.analyzerType());

        if (result.overallAlignment() != null) {
            root.put("overallAlignment", result.overallAlignment());
            root.put("overallScore", result.overallAlignment());
            root.put("overallGapRate", result.overallGapRate());
            root.put("compliance", result.compliance());
        } else {
            root.putNull("overallAlignment");
            root.putNull("overallScore");
            root.putNull("overallGapRate");
            root.putNull("compliance");
        }

        ArrayNode checklist = root.putArray("checklist");
        for (LearningObjectiveAlignmentResult.ObjectiveScore item : result.objectiveScores()) {
            ObjectNode node = checklist.addObject();
            node.put("topic", item.objective());
            node.put("found", item.matched());
            node.put("score", item.score());
            node.put("keywordScore", item.keywordScore());
            node.put("similarityScore", item.similarityScore());
            if (item.evidence() == null) {
                node.putNull("evidence");
            } else {
                node.put("evidence", item.evidence());
            }
            ArrayNode matchedKeywords = node.putArray("matchedKeywords");
            item.matchedKeywords().forEach(matchedKeywords::add);
        }

        ArrayNode missingTopics = root.putArray("missingTopics");
        result.missingObjectives().forEach(missingTopics::add);

        ArrayNode recommendations = root.putArray("recommendations");
        result.recommendations().forEach(recommendations::add);

        if (result.summary() == null) {
            root.putNull("summary");
        } else {
            root.put("summary", result.summary());
        }

        return root.toString();
    }
}
