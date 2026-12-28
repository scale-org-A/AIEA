# 2026-04-12 괴리율 산출근거 표시 컴포넌트 기능 Task

## 배경
- 현재 괴리율 재산출 페이지는 `gapRate`와 `lecturePrompt`만 보여주고 있다.
- 사용자는 괴리율 숫자뿐 아니라, 어떤 체크포인트가 발견/미발견 되었는지와 근거 문장을 확인하고 싶다.
- 감사 분석 결과(JSON)의 `checklist`, `missingTopics`, `recommendations`, `summary`가 이미 존재하므로 UI에 노출하면 설명 가능성이 크게 개선된다.

## 목표
- 괴리율 재산출 응답에 산출근거 데이터를 포함한다.
- 프론트에 `산출근거` 전용 컴포넌트를 추가해 체크리스트/근거문장/요약/개선권고를 표시한다.
- 산출근거가 없거나 파싱 실패한 경우에도 화면이 깨지지 않도록 폴백 UI를 제공한다.

## 범위

### Backend
- `InstructorSttInspectionResponse` 확장
  - `compliance` (`PASS|PARTIAL|FAIL`)
  - `overallScore` (정수)
  - `checklist` (topic, found, evidence, score)
  - `missingTopics` (문자열 배열)
  - `recommendations` (문자열 배열)
  - `summary` (문자열)
- `InstructorPostService.recalculateGapRate`에서 `auditResult` JSON을 파싱해 위 필드를 채운다.
- 파싱 실패 시 기존 동작(`gapRate`, `lecturePrompt`)은 유지하고 근거 필드는 `null/empty`로 반환한다.

### Frontend
- 타입 확장: `InstructorSttInspectionResult`에 근거 필드 추가
- 새 컴포넌트 추가(예시): `FrontEnd/client/src/components/instructor/GapRateEvidencePanel.tsx`
  - 상단: `compliance`, `overallScore`
  - 본문: 체크리스트(발견 여부, 점수, 근거문장)
  - 보조: 미충족 주제, 개선 권고, 요약
- `InstructorSttInspectionPage`에 컴포넌트 삽입
- 근거 데이터가 없을 때 안내 문구 표시

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/dto/InstructorSttInspectionResponse.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorPostServiceTest.java`

### Frontend
- `FrontEnd/client/src/types/instructor.ts`
- `FrontEnd/client/src/pages/InstructorSttInspectionPage.tsx`
- `FrontEnd/client/src/components/instructor/GapRateEvidencePanel.tsx` (신규)

## 구현 단계
1. 백엔드 DTO에 근거 필드를 추가한다.
2. `auditResult` JSON에서 `checklist/missingTopics/recommendations/summary`를 안전하게 파싱한다.
3. 재산출 응답에 파싱된 근거 데이터를 포함한다.
4. 프론트 타입을 DTO와 동일하게 확장한다.
5. `GapRateEvidencePanel` 컴포넌트를 구현한다.
6. 재산출 페이지에서 기존 괴리율 카드 아래에 근거 패널을 렌더링한다.
7. 근거 문장(`evidence`)이 `null`인 항목은 “근거 문장 없음”으로 표현한다.
8. 파싱 실패/빈 데이터 케이스에 대한 폴백 UI를 적용한다.

## 완료 기준
- 괴리율 재산출 후 화면에서 체크포인트별 산출근거를 확인할 수 있다.
- 각 항목에 대해 `발견 여부`, `점수`, `근거 문장`이 표시된다.
- 미충족 주제와 개선 권고가 리스트 형태로 노출된다.
- 근거 데이터가 없을 때도 페이지가 정상 렌더링된다.

## 테스트 항목
1. 정상 분석 결과에서 체크리스트/근거문장/요약 표시 확인
2. `evidence = null` 항목의 폴백 문구 표시 확인
3. 근거 필드 누락/파싱 실패 시 폴백 UI 표시 확인
4. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest"`
5. `cd FrontEnd/client && npm run -s build`

## 진행 상태
- 2026-04-12: task 초안 작성
- 2026-04-12: Frontend `GapRateEvidencePanel` 구현 및 `InstructorSttInspectionPage` 연동 완료
- 2026-04-12: Backend `InstructorSttInspectionResponse` 확장 및 `auditResult` 근거 파싱 로직 반영 완료
- 2026-04-12: `InstructorPostServiceTest` 보강(정상/파싱실패 케이스) 및 검증 완료
  - `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest"` 통과
  - `cd FrontEnd/client && npm run -s build` 통과
