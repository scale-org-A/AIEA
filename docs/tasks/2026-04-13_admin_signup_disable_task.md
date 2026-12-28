# 관리자 계정 회원가입 비활성화 task

## 목적
운영 정책에 맞춰 관리자 계정은 공개 회원가입으로 생성할 수 없도록 확실히 비활성화한다.  
현재 백엔드는 관리자 회원가입 엔드포인트를 노출하지 않지만, 프론트에는 관리자 회원가입 탭과 `/admin/auth/register` 호출 코드가 남아 있어 사용자 혼선과 404 오류 가능성이 있다. 이번 작업은 정책과 실제 UI/클라이언트 동작을 일치시키는 데 목적이 있다.

## 범위

### Backend
- 관리자 계정은 공개 회원가입 불가 정책을 유지하고, 일반 회원가입에서도 `ADMIN` role 생성이 차단되는 현재 규칙을 명시적으로 검증
- 보안 설정/문서에서 관리자 회원가입 엔드포인트가 없는 상태를 기준으로 정리
- 필요 시 관리자 계정 생성 방식(시드 데이터, DB 수동 생성, 별도 내부 스크립트)을 주석 또는 문서로 명확히 안내

### Frontend
- 관리자 인증 화면에서 `관리자 회원가입` 탭 제거 또는 비활성화
- `adminRegister()` 및 `/admin/auth/register` 참조 제거
- 인증 요청 예외 처리에서 더 이상 존재하지 않는 관리자 회원가입 엔드포인트를 인증 예외 목록에 포함하지 않도록 정리
- 일반 사용자 로그인 화면의 관리자 진입 링크는 `관리자 로그인` 의미로 유지

### Docs
- 기존 문서 중 관리자 회원가입 가능으로 읽히는 설명이 있으면 현재 정책에 맞게 정정
- README/API 설명에서 관리자 계정은 시스템 생성만 가능하다는 문구를 일관되게 유지

## 입력값 / 출력값

### 입력값
- `/admin/auth` 관리자 인증 페이지 진입
- 일반 사용자 인증 페이지의 관리자 로그인 링크 클릭
- 클라이언트 내부 인증 API 호출 목록

### 출력값
- 관리자 인증 페이지에는 로그인만 노출된다
- 클라이언트에서 `/api/admin/auth/register` 호출이 발생하지 않는다
- 문서상 관리자 계정 생성 정책이 `시스템 생성만 가능`으로 일치한다

## 수정 대상 파일

### Frontend
- `FrontEnd/client/src/pages/AdminAuthPage.tsx`
- `FrontEnd/client/src/services/authService.ts`
- `FrontEnd/client/src/services/apiClient.ts`
- `FrontEnd/client/src/pages/AuthPage.tsx` (문구 점검 필요 시)

### Backend
- `BackEnd/BE/README.md`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java` (정책 회귀 검증 보강 필요 시)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/admin/AdminAuthControllerTest.java` 또는 관련 테스트 (관리자 로그인 전용 구조 확인 필요 시)

### Docs
- `docs/tasks/2026-04-11_admin_auth_separation_complete.md`
- 관리자 회원가입 가능으로 서술된 추가 문서가 있으면 함께 정정

## 비수정 대상 파일
- 일반 학생/강사 회원가입 플로우
- 강사 승인, 인증 로그, 대시보드 권한 분기 로직
- 관리자 로그인 자체의 인증/토큰 발급 로직

## 구현 단계
1. `AdminAuthPage`에서 회원가입 탭과 이름 입력 UI를 제거하고 로그인 전용 화면으로 단순화한다.
2. `authService.ts`에서 `adminRegister()`와 관련 타입을 제거한다.
3. `apiClient.ts`의 인증 예외 엔드포인트 목록에서 `/admin/auth/register`를 제거한다.
4. `/auth` 화면과 기타 안내 문구를 점검해 `관리자 로그인` 의미가 정확히 전달되도록 정리한다.
5. README 및 task/완료 문서에서 관리자 회원가입 가능으로 남아 있는 문구를 정책에 맞게 수정한다.
6. 필요 시 테스트를 추가/수정해 관리자 계정 공개 회원가입 불가 정책이 회귀되지 않도록 한다.

## 단계별 구현 계획

### 1단계: 기준선 고정
- 현재 `/api/admin/auth/register` 실제 미노출 상태와 프론트 잔여 참조를 다시 확인한다.
- `rg "/admin/auth/register|adminRegister|관리자 회원가입"` 결과를 기준선으로 남긴다.
- 이 단계는 구현 착수 전 공통 인식 정리용이며, 코드 수정은 하지 않는다.

### 2단계: 프론트 UI 전용 작업
- `AdminAuthPage.tsx`를 로그인 전용 화면으로 정리한다.
- 회원가입 탭, 이름 입력 필드, signup 분기, signup 전용 에러 문구를 제거한다.
- 필요하면 `/auth` 페이지 문구만 최소 수정하되, 가능하면 이 단계에서는 `AdminAuthPage.tsx` 중심으로 끝낸다.

### 3단계: 프론트 서비스 전용 작업
- `authService.ts`에서 `AdminRegisterRequest`, `adminRegister()` 제거
- `apiClient.ts`에서 `/admin/auth/register` 예외 경로 제거
- 이 단계는 UI 단계와 분리 가능하지만, 두 작업 모두 프론트 영역이라 머지 전에 참조 누락만 다시 점검한다.

### 4단계: 백엔드/테스트 안전장치 작업
- 일반 회원가입에서 `ADMIN` role 차단 정책이 유지되는 테스트를 점검하거나 보강한다.
- 관리자 인증 컨트롤러가 로그인만 노출하는 상태를 확인하고 필요 시 테스트/문서를 보강한다.
- 백엔드 구현 로직 변경은 최소화하고 정책 회귀 방지에 집중한다.

### 5단계: 문서 정리 작업
- `BackEnd/BE/README.md` 문구를 정책에 맞게 최종 정리한다.
- 과거 task/완료 문서 중 관리자 회원가입 가능으로 남아 있는 설명을 정정한다.
- 문서 정리는 코드 수정이 끝난 뒤 수행해 최종 상태를 반영한다.

### 6단계: 통합 검증
- 프론트 검색으로 `/admin/auth/register`, `adminRegister` 잔존 여부 확인
- 프론트 빌드 수행
- 백엔드 관련 테스트 수행
- `/admin/auth` 수동 진입 시 로그인만 노출되는지 확인

## 병렬 작업 분할안

### 작업 A: 프론트 UI
- 담당 파일
- `FrontEnd/client/src/pages/AdminAuthPage.tsx`
- 선택 파일
- `FrontEnd/client/src/pages/AuthPage.tsx`
- 목표
- 관리자 인증 화면을 로그인 전용으로 단순화
- 충돌 방지 규칙
- `authService.ts`, `apiClient.ts`, README, docs는 수정하지 않는다.

### 작업 B: 프론트 서비스
- 담당 파일
- `FrontEnd/client/src/services/authService.ts`
- `FrontEnd/client/src/services/apiClient.ts`
- 목표
- 죽은 관리자 회원가입 API 참조 제거
- 충돌 방지 규칙
- `AdminAuthPage.tsx` 구조 변경은 하지 않는다.

### 작업 C: 백엔드/테스트
- 담당 파일
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/admin/AdminAuthControllerTest.java`
- 선택 파일
- `BackEnd/BE/README.md`
- 목표
- 정책 회귀 방지용 테스트 또는 문서 안전장치 추가
- 충돌 방지 규칙
- 프론트 파일은 수정하지 않는다.

### 작업 D: 문서 마감
- 담당 파일
- `docs/tasks/2026-04-11_admin_auth_separation_complete.md`
- `docs/tasks/2026-04-13_admin_signup_disable_task.md`
- `BackEnd/BE/README.md` (작업 C가 안 건드린 경우 우선 담당)
- 목표
- 현재 정책을 문서 전반에 일관되게 반영
- 충돌 방지 규칙
- 코드 파일은 수정하지 않는다.

## 충돌 최소화 원칙
- 한 작업자는 한 번에 한 영역만 소유한다. `UI`, `서비스`, `백엔드`, `문서`를 섞지 않는다.
- `README.md`는 문서 담당 1명만 최종 수정한다.
- `AuthPage.tsx`는 꼭 필요할 때만 수정하고, 가능하면 `AdminAuthPage.tsx`만 변경한다.
- 프론트 UI 작업과 프론트 서비스 작업은 서로 다른 파일만 수정한 뒤 마지막에 함께 검증한다.
- 문서 수정은 항상 코드 반영 후 마지막 단계에서 수행한다.
- 병렬 작업 중 공통 문자열 검색 키워드는 `/admin/auth/register`, `adminRegister`, `관리자 회원가입`으로 통일한다.

## 완료 조건
- `/admin/auth` 페이지에서 관리자 로그인만 가능하다.
- 프론트 코드베이스에 `/admin/auth/register` 호출 경로가 남아 있지 않다.
- 사용자/개발자 문서가 관리자 계정 정책을 동일하게 설명한다.
- 기존 관리자 로그인, 일반 회원가입, 일반 로그인 플로우에 회귀가 없다.

## 테스트 항목
1. `/admin/auth` 진입 시 회원가입 탭 없이 로그인 폼만 노출되는지 확인
2. 관리자 로그인 성공 시 기존처럼 `/admin/teacher-approvals`로 이동하는지 확인
3. 프론트 코드 검색 시 `adminRegister` 및 `/admin/auth/register` 참조가 제거되었는지 확인
4. 일반 사용자 회원가입(`STUDENT`, `INSTRUCTOR`)이 기존대로 동작하는지 확인
5. `cd FrontEnd/client && npm run -s build`
6. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.auth.AuthServiceTest" --tests "com.eduaudit.be.api.admin.AdminAuthControllerTest"`

## 의존성 / 주의사항
- 이미 배포된 관리자 계정 생성 방식이 별도 운영 절차에 의존한다면, UI 제거만으로 끝내지 말고 내부 생성 절차 문서를 함께 남기는 편이 안전하다.
- 과거 완료 문서에는 관리자 회원가입 엔드포인트 추가 이력이 남아 있으므로, 현재 코드와 문서 간 차이를 혼동하지 않도록 정정 또는 후속 메모가 필요하다.
- 사용자 경험상 `/admin/auth` 경로는 유지하되 의미를 `관리자 로그인`으로 축소하는 것이 링크/라우팅 회귀를 줄인다.

## 진행 상태
- 2026-04-13: task 초안 작성
- 2026-04-13: 프론트 관리자 회원가입 UI 제거 및 죽은 API 참조 정리 완료
- 2026-04-13: 관리자 공개 회원가입 미노출 정책 테스트/문서 반영 완료

## 구현 결과
- `AdminAuthPage`를 로그인 전용 화면으로 단순화했다.
- 프론트 서비스에서 `adminRegister()`와 `/admin/auth/register` 참조를 제거했다.
- `apiClient` 인증 예외 목록에서 존재하지 않는 관리자 회원가입 엔드포인트를 제거했다.
- 백엔드 테스트에 일반 회원가입의 `ADMIN` role 차단 케이스와 관리자 회원가입 엔드포인트 미노출 확인 케이스를 추가했다.
- README와 과거 완료 문서에 현재 관리자 계정 정책을 보정했다.

## 검증 결과
- `cd FrontEnd/client && npm run -s build` 통과
- `cd BackEnd/BE && $env:GRADLE_USER_HOME='.gradle-local'; ./gradlew test --tests "com.eduaudit.be.api.auth.AuthServiceTest" --tests "com.eduaudit.be.api.admin.AdminAuthControllerTest"` 통과

## 개선점
- 관리자 최초 계정 생성 절차를 시드 데이터나 내부 운영 스크립트로 표준화하고 별도 문서로 분리하면 운영 혼선을 더 줄일 수 있다.
- 관리자 로그인 화면에 `공개 회원가입 미지원` 안내를 더 명시적으로 넣거나 운영 문의 경로를 추가하면 지원 요청 대응이 쉬워진다.
- 추후 E2E 테스트에서 `/admin/auth` 화면에 회원가입 탭이 다시 생기지 않도록 회귀 시나리오를 자동화하는 것이 좋다.
- 프론트 프로덕션 빌드에서 메인 청크 크기 경고가 있으므로, 이후 동적 import 기반 코드 분할을 검토하는 편이 좋다.
