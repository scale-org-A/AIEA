# 2026-04-12 P1-E 감사 프롬프트 강건화 Task

## 목적
- 감사 LLM이 `missingTopics/checklist.topic`에 무의미 문자열을 반환하지 않도록 프롬프트 제약을 강화한다.

## 배경
- 모델 응답 품질은 입력 품질뿐 아니라 출력 제약의 명확성에도 크게 영향받는다.

## 소유 범위 (병렬 안전)
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/prompt/AuditPromptBuilder.java`
- 필요 시:
  - `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/ComplianceService.java` (응답 검증)

## 구현 항목
1. 시스템 프롬프트에 출력 금지 규칙 추가
  - 깨진 텍스트/무의미 토큰 금지
  - 한국어 주제명 우선
  - 불명확 항목은 `null` 또는 빈 배열
2. 출력 스키마 규칙 명확화
  - `topic`은 읽을 수 있는 자연어 문구만 허용
3. 필요 시 사후 검증 규칙과 재시도 조건 정리

## 완료 기준
- 동일 입력에서 비정상 토픽 출력 빈도가 유의미하게 감소한다.
- 기존 정상 케이스의 점수/요약 품질이 유지된다.

## 검증
1. 대표 입력셋(정상/잡음 포함)으로 응답 품질 비교
2. 비정상 토픽 생성 케이스 회귀 점검
3. 관련 단위/통합 테스트(가능 범위) 보강

## 진행 상태
- 2026-04-12: 병렬 분할 task 생성
- 2026-04-12: sub-agent 병렬 구현 반영
  - `AuditPromptBuilder`에 깨진 텍스트/무의미 토큰 금지, 불명확 항목 `null`/`[]` 규칙 추가
  - `ComplianceService`에 응답 사후 정제(`sanitizeAuditPayload`) 및 무의미 결과 재시도 트리거 추가
  - 테스트 추가:
    - `AuditPromptBuilderTest`
    - `ComplianceServiceTest`
