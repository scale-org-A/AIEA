package com.eduaudit.be.service.prompt;

/**
 * 감사 프롬프트 버전 관리.
 * 버전을 바꿀 때 CHANGELOG에 이유를 기록하세요.
 */
public final class PromptVersion {

    private PromptVersion() {}

    /** 현재 사용 중인 프롬프트 버전 */
    public static final String CURRENT_VERSION = "1.0.0";

    /**
     * 변경 이력
     * v1.0.0 (2026-04-08): 최초 작성.
     *   - CoT 4단계 분석 구조 도입
     *   - PASS/PARTIAL/FAIL 3단계 판정 (80이상 PASS, 50-79 PARTIAL, 50미만 FAIL)
     *   - Few-shot 2개 예시 (Pass 1, Fail 1)
     *   - 환각 방지 가드레일 추가
     *   - JSON 전용 출력 강제
     */
    public static final String CHANGELOG = """
            v1.0.0 (2026-04-08): 최초 작성.
              - CoT 4단계 분석 구조 도입
              - PASS/PARTIAL/FAIL 3단계 판정 (80이상 PASS, 50-79 PARTIAL, 50미만 FAIL)
              - Few-shot 2개 예시
              - 환각 방지 가드레일
            """;
}
