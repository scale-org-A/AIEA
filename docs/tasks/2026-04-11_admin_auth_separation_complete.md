# 2026-04-11 Admin Auth Separation 구현 완료

## 작업 요약
- 작업명: 관리자 인증 엔드포인트 분리 + 관리자 강사 승인 처리 연동
- 날짜: 2026-04-11
- 상태: 완료

## 구현 내용

### Backend
1. 관리자 전용 인증 엔드포인트 분리
- 당시 기준 `POST /api/admin/auth/register`
- `POST /api/admin/auth/login`

2. 관리자 인증 서비스 분리
- `AdminAuthService` 신규 구현
- 관리자 계정 생성 시 `role=ADMIN`, `approvalStatus=APPROVED` 고정

3. 일반 사용자 로그인과 관리자 로그인 분리
- 기존 `POST /api/auth/login`에서 `ADMIN` 계정 로그인 차단
- 에러코드 `ADMIN_ONLY_LOGIN` 추가

4. 보안 설정 갱신
- 당시 기준 `/api/admin/auth/register`, `/api/admin/auth/login` 공개 엔드포인트 허용
- 기존 `/api/admin/**`는 관리자 권한 유지

5. 관리자 승인 API 유지/연동
- `GET /api/admin/teachers/pending`
- `PATCH /api/admin/teachers/approval`

### Frontend
1. 관리자 전용 인증 화면 추가
- `/admin/auth` 라우트 신규
- 관리자 로그인/회원가입 탭 제공
- 성공 시 `/admin/teacher-approvals`로 이동

2. 관리자 인증 API 연동
- 당시 기준 `adminRegister()`, `adminLogin()` 추가
- `/api/admin/auth/*` 엔드포인트 호출

3. 일반 사용자 인증 화면에서 관리자 진입 링크 제공
- `/auth` 페이지에서 관리자 인증 페이지로 이동 가능

4. 관리자 강사 승인 화면과 연동 유지
- 승인 대기 목록 조회 및 승인/거절 동작 정상 연계

## 주요 변경 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/admin/AdminAuthController.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/admin/AdminAuthService.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/admin/dto/AdminRegisterRequest.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/admin/dto/AdminLoginRequest.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java` (수정)
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/SecurityConfig.java` (수정)
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/ErrorCode.java` (수정)

### Frontend
- `FrontEnd/client/src/pages/AdminAuthPage.tsx` (신규)
- `FrontEnd/client/src/routes/router.tsx` (수정)
- `FrontEnd/client/src/services/authService.ts` (수정)
- `FrontEnd/client/src/pages/AuthPage.tsx` (수정)

### Test
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/admin/AdminAuthServiceTest.java` (신규)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/admin/AdminAuthControllerTest.java` (신규)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java` (수정)

## 테스트 / 검증

### Backend
- 명령어:
  - `./gradlew test --tests "com.eduaudit.be.api.auth.AuthServiceTest" --tests "com.eduaudit.be.api.admin.AdminAuthServiceTest" --tests "com.eduaudit.be.api.admin.AdminAuthControllerTest" --tests "com.eduaudit.be.api.admin.AdminTeacherApprovalServiceTest" --tests "com.eduaudit.be.api.admin.AdminTeacherApprovalControllerTest"`
- 결과: `BUILD SUCCESSFUL`

### Frontend
- 명령어:
  - `npm run lint`
  - `npm run build`
- 결과: 모두 성공

## 남은 확인 사항
- 관리자 최초 계정 생성 정책(누구나 admin signup 가능 여부)은 운영 정책에 따라 추가 제한(초기 시드/시크릿) 검토 필요
- 운영 환경에서 `/api/admin/auth/*` 접근 제어(CORS, rate limit) 보강 권장

## 후속 변경 메모
- 2026-04-13 기준 현재 코드에서는 공개 관리자 회원가입을 더 이상 노출하지 않는다.
- 현재 관리자 인증 공개 엔드포인트는 `POST /api/admin/auth/login`만 유지된다.
- 관련 정리 task: `docs/tasks/2026-04-13_admin_signup_disable_task.md`
