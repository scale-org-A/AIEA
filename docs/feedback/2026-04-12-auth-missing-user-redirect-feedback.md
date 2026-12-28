# 버그 리포트
- 증상: DB 초기화(내용물 삭제) 이후 기존 토큰으로 보호 페이지 진입 시 로그인/회원가입 화면이 아닌 예외 페이지(`/error`)로 이동함
- 재현 방법:
  1. 로그인 후 보호 페이지 진입 가능한 상태를 만든다.
  2. DB 테이블 데이터를 비운다(스키마 유지).
  3. 같은 브라우저 세션에서 `/dashboard` 등 보호 페이지로 이동한다.
  4. 일부 API에서 `USER_NOT_FOUND` 또는 `401`이 발생하고 `/error`로 이동한다.
- 예상 원인: 인증/계정 상태 오류는 공통으로 로그인 화면 복귀 처리되어야 하나, 페이지 단위 `catch`가 먼저 `/error`로 라우팅함
- 실제 원인: API 인터셉터는 `401`만 처리했고, `USER_NOT_FOUND(404)`는 인증 오류로 분류하지 않아 페이지 `catch`의 `/error` 네비게이션이 실행됨
- 수정 대상:
  - FrontEnd/client/src/services/apiClient.ts
  - FrontEnd/client/src/pages/ErrorPage.tsx
  - BackEnd/BE/src/main/java/com/eduaudit/be/security/JwtAuthenticationFilter.java
- 수정 제안:
  - 응답 인터셉터에서 `401`뿐 아니라 `error.code === USER_NOT_FOUND`도 인증 세션 무효로 간주
  - 해당 케이스에서 로컬 auth/role 제거 후 로그인(`/`)으로 강제 이동
  - 리다이렉트 중에는 Promise를 보류해 페이지 단위 `/error` 이동 경쟁 조건 차단
- 우선순위: HIGH

## 실제 반영 내용
- 프론트 공통 인터셉터(`apiClient`)에서 `401` 또는 `USER_NOT_FOUND` 응답을 받으면 즉시 로그인 화면으로 리다이렉트하도록 반영함.
- 에러 페이지(`ErrorPage`)에도 인증/세션 소실 메시지(`UNAUTHORIZED`, `USER_NOT_FOUND` 등) 감지 시 `/`로 자동 복귀하는 안전장치를 추가함.
- 백엔드 JWT 필터(`JwtAuthenticationFilter`)에 `UsernameNotFoundException` 처리 분기를 추가해, 토큰 subject 사용자 삭제 상태를 `USER_NOT_FOUND` 인증 실패로 정규화함.
- 위 케이스에서 SecurityContext를 정리하고 감사로그(`INVALID_TOKEN_ACCESS`)를 남긴 뒤, 인증 엔트리포인트가 `401`을 반환하도록 흐름을 안정화함.

## 검증 결과
- Frontend: `npm run build` 성공
- Backend: `GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.auth.AuthServiceTest"` 성공
