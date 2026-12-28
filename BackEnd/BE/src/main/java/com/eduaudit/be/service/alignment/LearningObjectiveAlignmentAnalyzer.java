package com.eduaudit.be.service.alignment;

import java.util.List;

public interface LearningObjectiveAlignmentAnalyzer {

    String getAnalyzerType();

    LearningObjectiveAlignmentResult analyze(List<String> learningObjectives, String transcript);
}
