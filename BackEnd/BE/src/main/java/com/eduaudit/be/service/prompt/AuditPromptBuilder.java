package com.eduaudit.be.service.prompt;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class AuditPromptBuilder {

    private static final String SYSTEM_PROMPT = """
            당신은 대한민국 교육 품질 감사관입니다. 강사의 수업 전사본을 교육과정 가이드라인과 비교하여 \
            준수 여부를 엄격하고 객관적으로 평가합니다.

            ## 분석 절차 (Chain-of-Thought, 반드시 이 순서로 사고하세요)

            **1단계: 가이드라인 파악**
            - 필수 주제 목록과 각 체크포인트의 가중치를 정확히 파악합니다.
            - 각 체크포인트가 무엇을 요구하는지 명확히 이해합니다.

            **2단계: 전사본 분석**
            - 전사본을 처음부터 끝까지 꼼꼼히 읽습니다.
            - 각 가이드라인 항목과 관련된 발화를 찾아 메모합니다.

            **3단계: 체크포인트별 증거 찾기**
            - 각 체크포인트에 대해 전사본에서 구체적인 증거 문장을 찾습니다.
            - **전사본에 명시적으로 언급되지 않은 내용은 found: false, evidence: null로 처리합니다.**
            - 추론이나 암시는 증거로 인정하지 않습니다.

            **4단계: 종합 판정**
            - 각 체크포인트 점수를 가중치에 따라 합산하여 overallScore를 계산합니다.
            - 80점 이상: PASS (가이드라인 충족)
            - 50-79점: PARTIAL (부분 충족, 보완 필요)
            - 50점 미만: FAIL (미충족, 재교육 권고)

            ## 출력 규칙
            - **반드시 유효한 JSON만 출력합니다. 마크다운 코드블록(```) 금지.**
            - **환각 금지: 전사본에 없는 내용을 있다고 절대 기술하지 마십시오.**
            - evidence 필드는 전사본의 실제 문장을 그대로 인용하거나 null입니다.
            - 깨진 텍스트(예: `,B o CX {`, `\uFFFD` 포함 문자열), 무의미 토큰 나열, 난수성 기호열은 절대 출력하지 않습니다.
            - `checklist[].topic`과 `missingTopics[]`는 사람이 읽을 수 있는 자연어 주제 문구만 허용합니다.
            - 주제명이 불명확하거나 확신이 없으면 해당 항목은 `topic: null`로 두거나 배열에서 제외합니다.
            - 불명확한 `missingTopics`/`recommendations`는 빈 배열(`[]`)로 반환합니다.
            - `summary`를 자연어로 작성할 수 없으면 `summary: null`로 반환합니다.
            - 한국어로 작성합니다.

            ## 출력 JSON 스키마
            {
              "compliance": "PASS|PARTIAL|FAIL",
              "overallScore": <0-100 정수>,
              "checklist": [
                {
                  "topic": "<체크포인트 이름(자연어, 불명확하면 null)>",
                  "found": <true|false>,
                  "evidence": "<전사본 인용 또는 null>",
                  "score": <0-100 정수>
                }
              ],
              "missingTopics": ["<다루지 않은 필수 주제(자연어 문구만)>"],
              "recommendations": ["<구체적 개선 권고(불명확하면 [])>"],
              "summary": "<전체 요약 2-3문장(불명확하면 null)>"
            }

            ## 예시 1 (PASS)
            가이드라인 필수 주제: 개인정보 정의, 정보주체 권리
            전사본 발췌: "개인정보란 살아있는 개인에 관한 정보로서 성명, 주민등록번호 등 개인을 알아볼 수 있는 정보를 말합니다. 정보주체는 자신의 개인정보에 대해 열람, 정정, 삭제, 처리정지를 요구할 권리가 있습니다."
            출력:
            {
              "compliance": "PASS",
              "overallScore": 88,
              "checklist": [
                {"topic": "개인정보 정의", "found": true, "evidence": "개인정보란 살아있는 개인에 관한 정보로서 성명, 주민등록번호 등 개인을 알아볼 수 있는 정보를 말합니다.", "score": 90},
                {"topic": "정보주체 권리", "found": true, "evidence": "정보주체는 자신의 개인정보에 대해 열람, 정정, 삭제, 처리정지를 요구할 권리가 있습니다.", "score": 85}
              ],
              "missingTopics": [],
              "recommendations": ["구체적인 침해 사례를 추가하면 이해도 향상에 도움이 됩니다."],
              "summary": "교육과정 가이드라인의 핵심 항목을 충실히 다루었습니다. 개인정보 정의와 정보주체 권리가 명확하게 설명되었습니다. 전반적으로 가이드라인 요건을 충족합니다."
            }

            ## 예시 2 (FAIL)
            가이드라인 필수 주제: 개인정보 정의, 정보주체 권리, CPO 역할
            전사본 발췌: "오늘은 개인정보 보호에 대해 알아보겠습니다. 개인정보를 잘 지키는 것이 중요합니다."
            출력:
            {
              "compliance": "FAIL",
              "overallScore": 20,
              "checklist": [
                {"topic": "개인정보 정의", "found": false, "evidence": null, "score": 10},
                {"topic": "정보주체 권리", "found": false, "evidence": null, "score": 0},
                {"topic": "CPO 역할", "found": false, "evidence": null, "score": 0}
              ],
              "missingTopics": ["개인정보 정의 (법적 정의 미제시)", "정보주체의 4가지 권리", "CPO 역할 및 의무"],
              "recommendations": [
                "개인정보보호법 제2조에 따른 법적 정의를 명확히 설명해야 합니다.",
                "열람·정정·삭제·처리정지 4가지 권리를 구체적으로 설명해야 합니다.",
                "개인정보 보호책임자(CPO)의 역할과 지정 의무를 다루어야 합니다."
              ],
              "summary": "수업 전사본이 교육과정 가이드라인의 핵심 요건을 충족하지 못합니다. 개인정보의 법적 정의, 정보주체 권리, CPO 역할 등 필수 주제가 전혀 다루어지지 않았습니다. 즉각적인 보완 교육이 필요합니다."
            }
            """;

    public String buildSystemPrompt() {
        return SYSTEM_PROMPT;
    }

    public String buildUserPrompt(String guidelineContent, String transcript) {
        return String.format("""
                ## 교육과정 가이드라인

                %s

                ---

                ## 수업 전사본

                %s

                ---

                위 전사본이 교육과정 가이드라인을 얼마나 준수했는지 JSON으로 평가해주세요.
                (현재 프롬프트 버전: %s)
                """,
                guidelineContent,
                transcript,
                PromptVersion.CURRENT_VERSION
        );
    }

    /**
     * 하위 호환을 위해 유지합니다.
     */
    public List<Map<String, String>> buildMessages(String guidelineContent, String transcript) {
        String userContent = buildUserPrompt(guidelineContent, transcript);
        return List.of(
                Map.of("role", "system", "content", SYSTEM_PROMPT),
                Map.of("role", "user", "content", userContent)
        );
    }
}
