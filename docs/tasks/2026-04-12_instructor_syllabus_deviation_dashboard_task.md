# 2026-04-12 강의계획서 기반 괴리율 대시보드 기능 Task

## 목적
- STT 결과를 강의계획서(과목별 학습목표) 기준으로 비교해 `일치율/괴리율`을 산출한다.
- 산출 결과를 선생님 대시보드에서 기간별 추이로 시각화한다.
- 점수 산출 근거(근거 문장/누락 주제)를 확인 가능한 형태로 제공한다.

## 현재 점검 결과

### 이미 구현됨
- STT 파이프라인(녹화 업로드 -> 전사 -> 분석)은 동작한다.
- `overallScore`를 기반으로 `gapRate = 100 - score` 계산 로직이 있다.
- 괴리율 응답 API(`/api/instructor/dashboard/deviation`)가 존재한다.

### 미완/리스크
- 프론트 대시보드에서 `dashboard/deviation` API 호출/차트 렌더링이 없다.
- 분석 기준이 과목별 강의계획서가 아니라 기본 가이드라인(default guideline) 중심이다.
- 포스트 생성 시 `syllabusText/syllabusFile` 파라미터가 컨트롤러에 있으나 분석 파이프라인에는 연결되지 않는다.
- 핵심 경로(괴리율 API, 대시보드 표시)의 테스트 커버리지가 부족하다.

## 근거 코드
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/AuditOrchestrator.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `FrontEnd/client/src/services/instructorService.ts`
- `FrontEnd/client/src/pages/DashboardPage.tsx`

## 범위

### In Scope
- 과목별 학습목표를 감사 프롬프트 기준으로 주입
- 괴리율 API 스키마 확정 및 프론트 연동
- 대시보드 괴리율 요약 카드 + 시계열 차트 + 필터(기간/과목)
- 단위/통합 테스트 추가

### Out of Scope
- STT 모델 교체/고도화
- 관리자/학생 화면 개편
- 가이드라인 관리 UI 전면 재설계

## 상세 작업 항목

1. 분석 기준 정합화(백엔드)
- `AuditOrchestrator` 또는 `InstructorPostService`에서 과목(`courseId`)의 `learningObjectives`를 읽어 감사 프롬프트에 포함한다.
- 과목별 목표가 비어있을 때만 default guideline으로 폴백한다.
- 분석 입력(어떤 기준으로 비교했는지)을 로그/결과에 추적 가능하게 남긴다.

2. 괴리율 산출 규칙 명시(백엔드)
- `alignmentScore`, `gapRate`의 정의를 문서화한다.
- 소수점/반올림/결측치 처리 규칙을 고정한다.
- `series` 항목에 차트용 필드(`postId`, `recordedAt`, `alignmentScore`, `gapRate`) 일관성 보장.

3. 괴리율 API 계약 고정(백엔드)
- `/api/instructor/dashboard/deviation?from=YYYY-MM-DD&to=YYYY-MM-DD&courseId=` 계약 확정.
- 날짜 역전, 빈 데이터, 권한 오류 케이스 응답을 명확화.

4. 프론트 서비스/타입 추가
- `instructorService.ts`에 `fetchInstructorDeviation()` 추가.
- `types/instructor.ts`에 `InstructorDeviationResponse` 타입 추가.

5. 대시보드 UI 연동
- `DashboardPage.tsx`에서 초기 로드/필터 변경 시 괴리율 API 호출.
- 다음 UI를 추가:
  - 요약 카드: 평균 일치율, 평균 괴리율, 분석 강의 수
  - 시계열 차트: 강의별 일치율/괴리율 추이
  - 필터: 과목, 기간(기본 최근 30일)
- 빈 데이터/오류 상태 UI 제공.

6. 근거 확인 UX(선택)
- 차트 포인트 클릭 시 해당 강의의 점수/시간/제목 표시.
- 필요 시 상세 팝오버(누락 주제, 권고사항) 연결.

7. 테스트 보강
- 백엔드: `InstructorPostService.getDeviation()` 정상/엣지 케이스 테스트.
- 백엔드: 과목별 학습목표 주입 경로 테스트(목표 있음/없음 폴백).
- 프론트: 대시보드 괴리율 섹션 렌더링/필터 동작 테스트.

8. 문서 반영
- API 문서(`docs/platform-pages-and-api.md`)에 괴리율 API/응답 예시 추가.
- 본 Task 완료 시 `*_complete.md` 작성.

## 완료 기준 (Acceptance Criteria)
- 강의 업로드 완료 후 대시보드에서 기간별 괴리율 차트가 보인다.
- 과목 필터를 바꾸면 해당 과목 기준으로 차트/요약값이 변경된다.
- 분석 기준이 강의계획서 학습목표를 우선 사용한다(목표 없을 때만 default guideline).
- `from > to` 등 잘못된 입력은 4xx + 명확한 메시지로 처리된다.
- 관련 백엔드/프론트 테스트가 추가되고 통과한다.

## 구현 순서 제안
1. 백엔드 분석 기준(학습목표 주입) 정리
2. 괴리율 API 계약/테스트 고정
3. 프론트 타입/서비스 추가
4. 대시보드 UI(요약 + 차트 + 필터) 구현
5. 통합 검증 및 문서 업데이트

## 진행 상태
- 2026-04-12: 현행 코드 점검 완료, task 초안 작성
- 2026-04-12: 1차 구현 완료(백엔드 기준 반영 + 프론트 대시보드 연동)

## 구현 결과
- 백엔드 분석 기준에서 `guidelineId`가 없는 경우, `courseId` 기반 `learningObjectives`를 우선 사용하도록 반영했다.
- 과목 학습목표가 비어 있거나 과목 조회가 불가한 경우 default guideline으로 폴백하도록 처리했다.
- STT 점검 프롬프트 생성 시에도 과목 학습목표를 우선 반영하도록 정합성을 맞췄다.
- 대시보드 괴리율 API의 `from`, `to` 파라미터를 선택값으로 열어(미입력 시 서비스 기본값 사용) 조회 유연성을 높였다.
- 프론트에 괴리율 연동을 추가했다.
  - `fetchInstructorDeviation()` API 함수 추가
  - `InstructorDeviationResponse` 타입 추가
  - 대시보드 필터(과목/기간), 요약 카드, 추이 차트 UI 추가
  - 빈 데이터/오류 상태 메시지 처리

## 검증 결과
- Frontend: `cd FrontEnd/client && npm run -s build` 통과
- Backend: `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew compileJava --rerun-tasks` 통과
- Backend: `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest"` 통과

## 개선점
- 점수 재현성 강화: 현재 `overallScore`는 LLM 응답 의존도가 높아 흔들릴 수 있으므로, 중장기적으로는 서버측 보조 산식(체크포인트 매칭 기반) 도입이 필요하다.
- 근거 가시성 강화: 대시보드 차트 포인트 클릭 시 `missingTopics`, `recommendations`, `evidence`를 바로 볼 수 있는 상세 패널이 필요하다.
- 테스트 보강: `getDeviation()`의 날짜 역전/빈 데이터/courseId 필터 조합 테스트를 별도 케이스로 확장해야 한다.
- 프롬프트 구성 통합: `AuditOrchestrator`와 `InstructorPostService`의 과목 기반 가이드라인 텍스트 생성 로직을 공용 유틸로 합쳐 중복을 줄일 필요가 있다.
- 성능 개선: 괴리율 조회 응답은 기간 필터가 커질수록 비용이 증가하므로, 월/주 단위 집계 캐시를 도입하면 대시보드 체감 속도를 개선할 수 있다.
