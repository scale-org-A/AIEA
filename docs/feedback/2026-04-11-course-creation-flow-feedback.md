# 2026-04-11 Course Creation Flow Feedback

## 2026-04-13 업데이트
- 이 feedback은 `과목 개설 -> 녹화 업로드` 1차 구현 기록으로 유지한다.
- 이후 방향은 `docs/tasks/2026-04-13_course_flow_without_weekly_txt_task.md`를 기준으로 재정리한다.
- 현재 기준 과목 생성 계약은 `POST /api/instructor/courses`에 `name`, `syllabusFile`, optional `syllabusText`이며, 괴리율 기준 텍스트는 `learningObjectives -> syllabusText -> fallback` 순서를 사용한다.

## 작업 요약
- `project_list.md` 7.2 플로우 중 누락됐던 `과목 개설 -> 과목 선택 후 녹화 업로드`를 구현/검증했다.
- AGENTS 규약대로 backend/frontend task 문서를 분리하고, backend/frontend/debug sub-agent를 순서대로 사용했다.

## 검증 결과
- PASS: 강사 과목 개설 API 구현
  - `POST /api/instructor/courses` (multipart: `name`, `syllabusFile`, optional `syllabusText`)
  - 코드: `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseController.java`
- PASS: 과목코드 자동 생성 및 중복 회피
  - 8자리 영문+숫자(`A-Z0-9`) 생성 + 충돌 시 재시도
  - 코드: `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- PASS: 강의계획서 PDF 제약 적용
  - MIME 또는 파일 확장자 기준 PDF만 허용, 아닐 경우 `INVALID_FILE_TYPE`
  - 코드: `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- PASS: 녹화 포스팅 시 과목 소유권 검증
  - 본인 과목이 아니면 `COURSE_ACCESS_DENIED`
  - 코드: `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- PASS: 강사 대시보드 과목 개설 UI + 녹화 페이지 과목 드롭다운 연동
  - 과목 생성 폼/목록 표시, 녹화 업로드 시 선택 과목 검증
  - 코드: `FrontEnd/client/src/pages/DashboardPage.tsx`, `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`

## 테스트 / 빌드 결과
- PASS: `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest"`
  - 결과: `BUILD SUCCESSFUL`
- PASS: `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.admin.AdminAuthLogControllerTest" --tests "com.eduaudit.be.api.admin.AdminAuthServiceTest" --tests "com.eduaudit.be.api.auth.AuthServiceTest" --tests "com.eduaudit.be.security.TokenBlacklistServiceTest"`
  - 결과: `BUILD SUCCESSFUL`
- PASS: `cd FrontEnd/client && npm run build`
  - 결과: `vite build` 성공

## 개선점
- P1: 주차별 TXT 생성 의존을 제거한 새 플로우 기준으로 문서/테스트/화면을 다시 정리한다.
- P2: 강의계획서 파싱을 현재 베스트에포트 추출 기준에서 더 안정적인 PDF 텍스트 품질 개선으로 확장한다.
- P3: 녹화 페이지에서 선택 과목의 `courseCode`와 `learningObjectives`를 더 명확히 보여줘 업로드 전 확인성을 높인다.

## 남은 리스크
- CLI 환경 제약으로 MediaRecorder 기반 실제 브라우저 E2E(화면권한/마이크권한)는 미검증 상태다.
