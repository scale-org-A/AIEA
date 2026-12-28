package com.eduaudit.be.service.alignment;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class KeywordTfidfLearningObjectiveAlignmentAnalyzerTest {

    private final KeywordTfidfLearningObjectiveAlignmentAnalyzer analyzer =
            new KeywordTfidfLearningObjectiveAlignmentAnalyzer();

    @Test
    void analyzeReturnsObjectiveScoresAndOverallAlignment() {
        LearningObjectiveAlignmentResult result = analyzer.analyze(
                List.of(
                        "스택의 개념을 이해한다",
                        "push와 pop 연산의 동작 원리를 설명할 수 있다",
                        "배열을 이용한 스택 구현 방법을 이해한다"
                ),
                """
                이번 강의에서는 스택 자료구조에 대해 배웁니다. 스택은 후입선출 구조입니다.
                push 연산은 데이터를 넣는 것이고 pop 연산은 데이터를 꺼내는 것입니다.
                배열을 사용해서 스택을 구현할 수 있습니다.
                """
        );

        assertThat(result.analysisState()).isEqualTo(LearningObjectiveAlignmentResult.AnalysisState.READY);
        assertThat(result.objectiveScores()).hasSize(3);
        assertThat(result.overallAlignment()).isNotNull().isGreaterThanOrEqualTo(40);
        assertThat(result.overallGapRate()).isEqualTo(100 - result.overallAlignment());
        assertThat(result.objectiveScores())
                .allSatisfy(item -> assertThat(item.score()).isBetween(0, 100));
    }

    @Test
    void analyzeHandlesMissingObjectives() {
        LearningObjectiveAlignmentResult result = analyzer.analyze(List.of(), "스택 강의입니다.");

        assertThat(result.analysisState()).isEqualTo(LearningObjectiveAlignmentResult.AnalysisState.NO_OBJECTIVES);
        assertThat(result.overallAlignment()).isNull();
        assertThat(result.objectiveScores()).isEmpty();
    }
}
