# 2026-04-12 P0-B 주제 품질 게이트 Task

## 목적
- `checklist.topic`, `missingTopics`에 깨진 문자열/무의미 토큰이 노출되지 않도록 백엔드 정제 규칙을 강화한다.

## 배경
- 감사 응답 JSON이 비정상 문자열을 포함하면 현재 UI까지 그대로 전달될 수 있다.
- 최소한 파싱 계층에서 품질 게이트를 통과한 값만 응답해야 한다.

## 소유 범위 (병렬 안전)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- 테스트:
  - `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorPostServiceTest.java`

## 구현 항목
1. 토픽 품질 평가 함수 정의(길이/가독성/문자셋/깨짐 패턴)
2. `checklist.topic` 품질 미달 항목 필터링 또는 대체 처리
3. `missingTopics`를 미충족 체크리스트 기준으로 교차 검증
4. 기준 미달 시 안전 대체값(정상 미충족 토픽) 제공

## 완료 기준
- 깨진 문자열이 `missingTopics` 응답으로 내려오지 않는다.
- `checklist`와 `missingTopics`의 의미적 일관성이 유지된다.
- 기존 정상 케이스 점수/괴리율 계산은 깨지지 않는다.

## 검증
1. 정상 감사 JSON에서 기존 동작 유지 확인
2. 비정상 문자열 포함 JSON에서 필터링/대체 확인
3. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest"`

## 진행 상태
- 2026-04-12: 병렬 분할 task 생성
- 2026-04-12: `InstructorPostService`에 토픽 가독성/깨짐 필터 및 fallback 강화 로직 반영
- 2026-04-12: `InstructorPostServiceTest` 비정상 토픽 회귀 케이스 추가 및 통합 테스트 통과
