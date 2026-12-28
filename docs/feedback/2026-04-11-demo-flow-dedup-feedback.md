# 데모 플로우 중복 제거 결과 (2026-04-11)

## 요약
- 목표: 기존 데모 흐름을 재사용하면서 중복 코드를 줄이고 유지보수 포인트를 단일화
- 범위: 백엔드 임시 업로드 파일 저장 로직 공용화, 프론트 에러 파싱 공용 유틸 재사용
- 방식: backend/frontend sub-agent 병렬 개발 후 owner 검증

## 수행 결과
### 1) 백엔드 중복 제거
- `UploadController`와 `InstructorPostService`에 있던 임시 파일 저장 중복 로직을 제거함
- 공용 메서드 추가:
  - `FileService.saveMultipartToTemp(MultipartFile file, String filePrefix)`
- 적용 결과:
  - 업로드 API: `fileService.saveMultipartToTemp(audio, jobId)`
  - 강사 포스팅: `fileService.saveMultipartToTemp(recordingFile, "post_" + analysisJobId)`
- 유지된 계약:
  - 임시 저장 디렉토리: `java.io.tmpdir/edu-audit`
  - 파일 처리 실패 시 `FILE_PROCESSING_ERROR`
  - 기존 job/prefix 식별 규칙 유지

### 2) 프론트 중복 제거
- `InstructorRecordingPage` 내부 로컬 에러 파싱 함수를 제거함
- 공용 유틸 재사용:
  - `extractHttpErrorMessage` 사용으로 에러 메시지 경로 통일
- 유지된 동작:
  - 상태 조회 실패/포스팅 실패 fallback 메시지 유지
  - 녹화/트리밍/포스팅 UX 변화 없음

## 검증 결과
- 백엔드 테스트
  - `./gradlew test --tests "com.eduaudit.be.api.auth.AuthServiceTest" --tests "com.eduaudit.be.api.admin.AdminAuthServiceTest" --tests "com.eduaudit.be.api.admin.AdminAuthLogControllerTest" --tests "com.eduaudit.be.security.TokenBlacklistServiceTest"`
  - 결과: `BUILD SUCCESSFUL`
- 프론트 빌드
  - `npm run build`
  - 결과: 성공 (`tsc -b && vite build`)

## 변경 파일
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/FileService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/upload/UploadController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- `docs/tasks/backend/2026-04-11_demo_flow_dedup_backend_task.md`
- `docs/tasks/frontend/2026-04-11_demo_flow_dedup_frontend_task.md`
- `docs/tasks/debug/2026-04-11_demo_flow_dedup_debug_task.md`

## 개선점
### P1
- `FileService.saveMultipartToTemp` 단위 테스트를 추가해 확장자 보존/예외 경로를 고정 검증할 필요가 있음

### P2
- 현재 업로드 파일명 충돌 가능성은 낮지만(`jobId` 기반), 공용 메서드에 optional suffix 정책을 추가하면 재사용 범위를 더 넓힐 수 있음

### P2
- `InstructorRecordingPage`의 긴 단일 파일 구조를 `recording capture`, `trim`, `post submit` 훅/유틸로 분리하면 다음 기능(과목개설 연동, STT 진행 UX) 확장 시 충돌을 줄일 수 있음

### P3
- `AuditOrchestrator`의 STT 임시 비활성화 구간(`STT DISABLED TEMPORARILY`)은 데모 단계 이후 우선 복구가 필요함
