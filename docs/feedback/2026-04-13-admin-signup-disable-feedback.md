# 2026-04-13 Admin Signup Disable Feedback

## 구현 결과 요약
- 관리자 공개 회원가입 흐름을 프론트에서 제거해 현재 백엔드 정책과 UI를 일치시켰다.
- `/api/admin/auth/register` 관련 죽은 참조를 정리해 404 혼선 가능성을 줄였다.
- 테스트와 문서까지 함께 갱신해 회귀 가능성을 낮췄다.

## 이번 개발에서 반영된 항목

### 1) 관리자 인증 화면 로그인 전용화
- `AdminAuthPage`에서 회원가입 탭, 이름 입력, signup 분기를 제거했다.
- 관리자 인증 화면은 이제 로그인만 제공한다.
- 반영 파일:
  - `FrontEnd/client/src/pages/AdminAuthPage.tsx`

### 2) 죽은 관리자 회원가입 API 참조 제거
- `adminRegister()`와 관련 타입을 삭제했다.
- 인증 예외 엔드포인트 목록에서 `/admin/auth/register`를 제거했다.
- 반영 파일:
  - `FrontEnd/client/src/services/authService.ts`
  - `FrontEnd/client/src/services/apiClient.ts`

### 3) 정책 회귀 방지 테스트 추가
- 일반 회원가입에서 `ADMIN` role 사용 시 차단되는 테스트를 추가했다.
- 관리자 회원가입 엔드포인트가 실제로 노출되지 않는 상태를 컨트롤러 테스트에 반영했다.
- 반영 파일:
  - `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java`
  - `BackEnd/BE/src/test/java/com/eduaudit/be/api/admin/AdminAuthControllerTest.java`

### 4) 문서 정합성 보정
- README에 관리자 로그인 엔드포인트와 계정 생성 정책을 명시했다.
- 과거 완료 문서에는 현재 기준 후속 변경 메모를 추가했다.
- 반영 파일:
  - `BackEnd/BE/README.md`
  - `docs/tasks/2026-04-11_admin_auth_separation_complete.md`
  - `docs/tasks/2026-04-13_admin_signup_disable_task.md`

## 검증 결과

### Frontend
- 실행 명령:
  - `cd FrontEnd/client && npm run -s build`
- 결과: PASS

### Backend
- 실행 명령:
  - `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.auth.AuthServiceTest" --tests "com.eduaudit.be.api.admin.AdminAuthControllerTest"`
- 결과: PASS

## 개선점

1. 관리자 계정 생성 절차 문서화 강화
- 현재는 공개 회원가입만 제거된 상태라 운영자가 실제로 어떻게 최초 관리자 계정을 만들지 별도 문서가 있으면 더 안전하다.

2. 관리자 로그인 화면의 지원 안내 보강
- `관리자 계정은 운영 절차로 발급됩니다` 같은 문구나 문의 경로를 넣으면 사용자 혼란이 더 줄어든다.

3. UI 회귀 E2E 테스트 추가
- `/admin/auth`에 회원가입 탭이 다시 노출되지 않도록 브라우저 기반 회귀 테스트를 추가하는 것이 좋다.

4. 프론트 번들 크기 최적화
- 이번 변경과 직접 관련은 없지만, 프로덕션 빌드에서 500kB 초과 청크 경고가 확인됐다.
- 이후 관리자/대시보드 계열 페이지를 기준으로 동적 import를 검토하면 초기 로딩 부담을 줄일 수 있다.
