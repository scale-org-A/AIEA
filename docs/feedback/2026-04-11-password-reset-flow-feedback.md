# 2026-04-11 Password Reset Flow Feedback

## 기능
비밀번호 재설정 플로우 (`/auth` 링크 → `/auth/reset` → `POST /api/auth/reset-password`)

## 최종 이슈 요약

### 1) 이메일 인증 없는 즉시 재설정 구조 (High)
- 현재는 이메일 주소와 새 비밀번호만 알면 재설정 요청이 가능해, 계정 소유자 검증이 부족함

보완 제안:
- 재설정 토큰 기반 2단계 플로우 도입 (`요청` + `토큰 검증 후 변경`)
- 토큰 만료시간/1회성 사용/재사용 방지 적용

대상 파일:
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java`
- `FrontEnd/client/src/pages/PasswordResetPage.tsx`
- `FrontEnd/client/src/services/authService.ts`

### 2) 비밀번호 정책 검증 일관성 강화 필요 (Medium)
- 프론트 검증과 백엔드 검증 기준이 분리되면 우회 입력 또는 사용자 혼선 가능

보완 제안:
- 백엔드에서 최소 길이/복잡도 정책을 단일 기준으로 강제
- 프론트는 동일 정책 문구를 표시하도록 동기화

대상 파일:
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/ResetPasswordRequest.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java`
- `FrontEnd/client/src/pages/PasswordResetPage.tsx`

### 3) 재설정 시도 보호 장치 부족 (Low)
- 반복 호출 제한이 없어 자동화된 대량 요청에 취약할 수 있음

보완 제안:
- IP/이메일 기준 rate limit 적용
- 실패 횟수 임계치 초과 시 지연 또는 임시 차단 적용

대상 파일:
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/SecurityConfig.java`

## 개선점 (우선순위 기준)
- **P1**: 이메일 인증 토큰 기반 재설정 플로우로 전환
  - 대상 파일: `AuthController.java`, `AuthService.java`, `PasswordResetPage.tsx`, `authService.ts`
- **P2**: 비밀번호 정책 백엔드 강제 + 프론트 정책 문구 동기화
  - 대상 파일: `ResetPasswordRequest.java`, `AuthService.java`, `PasswordResetPage.tsx`
- **P3**: 재설정 요청 rate limit 및 감사 로그 도입
  - 대상 파일: `SecurityConfig.java`, `AuthController.java`

## 참고
- 현재 구현 범위(`AuthPage` 링크, `/auth/reset`, `resetPassword`, `POST /api/auth/reset-password`, 테스트)는 기능 동작 기준 충족
- 다음 스프린트에서는 인증 강화(P1)를 우선 반영 권장
