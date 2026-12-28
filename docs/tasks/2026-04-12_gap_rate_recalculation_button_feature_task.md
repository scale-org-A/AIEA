# 2026-04-12 괴리율 재산출 버튼 기능 Task

## 배경
- 현재 대시보드 `최근 업로드 작업`의 액션은 `STT 점검`이며, 점검 API는 STT 전사와 프롬프트 확인 중심이다.
- 요구사항은 `STT 점검`이 아니라 `괴리율 재산출`을 즉시 수행하는 버튼으로 전환하는 것이다.
- 버튼 클릭 시 최신 STT 전사 결과를 기반으로 괴리율을 다시 계산하고, 계산 결과를 저장해야 한다.

## 목표
- 대시보드 액션 버튼 라벨을 `괴리율 재산출`로 변경한다.
- 버튼 클릭 시 `녹화본 -> STT 추출 -> 감사 분석 -> overallScore/gapRate 재산출`을 수행한다.
- 재산출 결과를 `audit_jobs`의 `transcription`, `audit_result`에 반영하고, 대시보드/괴리율 조회 데이터에 즉시 반영한다.

## 범위

### Backend
- 재산출 API 추가: `POST /api/instructor/posts/{postId}/gap-rate/recalculate`
- 재산출 흐름
  - 기존 녹화 데이터로 STT 재추출
  - 과목 기반 가이드라인(주차별 TXT 우선)으로 감사 분석 재실행
  - `audit_result` 갱신 후 점수 재계산
- 응답에 재산출된 `gapRate`와 점검용 프롬프트(선택)를 포함
- 기존 `stt-inspection` API는 하위호환을 위해 동일 동작으로 위임 가능

### Frontend
- 대시보드 버튼 텍스트를 `STT 점검` -> `괴리율 재산출`로 변경
- 클릭 시 재산출 API 호출 (페이지 이동 없이 즉시 실행)
- 성공 시 최근 작업/괴리율 데이터를 재조회해 최신 수치 반영
- 실패 시 기존 에러 영역에 명확한 메시지 노출

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorPostServiceTest.java`

### Frontend
- `FrontEnd/client/src/pages/DashboardPage.tsx`
- `FrontEnd/client/src/services/instructorService.ts`
- `FrontEnd/client/src/pages/InstructorSttInspectionPage.tsx` (필요 시 라벨/호출명 정리)

## 구현 단계
1. 백엔드에 `recalculateGapRate` 서비스 메서드를 추가한다.
2. `POST /posts/{postId}/gap-rate/recalculate` 엔드포인트를 추가한다.
3. 기존 `stt-inspection` 엔드포인트는 동일 메서드 위임으로 정리한다.
4. 프론트 서비스에 `recalculateInstructorPostGapRate(postId)`를 추가한다.
5. 대시보드 액션 버튼 라벨을 `괴리율 재산출`로 변경한다.
6. 버튼 클릭 시 재산출 API를 호출하고, 성공 후 최근 작업/괴리율 데이터를 재조회한다.
7. 성공/실패 메시지와 버튼 비활성화 상태를 정리한다.
8. 관련 테스트를 보강하고 회귀를 확인한다.

## 완료 기준
- 대시보드 액션 버튼이 `괴리율 재산출`로 표시된다.
- 버튼 클릭 시 API 호출 후 `gapRate`가 재계산되어 저장된다.
- 재계산 직후 대시보드 리스트/괴리율 조회 결과가 최신값으로 반영된다.
- 실패 시 사용자에게 재시도 가능한 오류 메시지가 표시된다.

## 테스트 항목
1. 대시보드 버튼 라벨이 `괴리율 재산출`로 노출되는지 확인
2. 버튼 클릭 시 재산출 API가 호출되는지 확인
3. 재산출 성공 후 최근 작업/괴리율 데이터가 갱신되는지 확인
4. STT/분석 실패 시 오류 메시지가 표시되는지 확인
5. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest"`
6. `cd FrontEnd/client && npm run -s build`

## 진행 상태
- 2026-04-12: task 초안 작성

