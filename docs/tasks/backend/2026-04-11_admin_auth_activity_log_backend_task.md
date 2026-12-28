# 목적
Admin 계정의 `계정 생성`, `로그인`, `로그아웃` 시 어떤 기능에서 어떤 보안/감사 로그가 남는지 명확히 정의하고, 서버에서 즉시 추적 가능한 최소 로그 기능(MVP)을 구현한다.

# 범위
- Backend 인증 로직 내 이벤트 로그 추가
- Admin 인증 이벤트 성공/실패 분리 기록
- 공용 로그아웃 경로(`/api/auth/logout`)에서 `ADMIN` 사용자 로그 분리 기록
- 로그 민감정보 보호(비밀번호/토큰 원문 금지)

## 기능별 로그 매핑 (토의 합의안)
| 기능 | 엔드포인트 | 성공 로그 | 실패 로그 | 구현 위치 |
|---|---|---|---|---|
| Admin 계정 생성 | `POST /api/admin/auth/register` | `ADMIN_AUTH_REGISTER_SUCCESS` | `ADMIN_AUTH_REGISTER_FAILURE` | `AdminAuthService.register` |
| Admin 로그인 | `POST /api/admin/auth/login` | `ADMIN_AUTH_LOGIN_SUCCESS` | `ADMIN_AUTH_LOGIN_FAILURE` | `AdminAuthService.login` |
| Admin 로그아웃 | `POST /api/auth/logout` | `ADMIN_AUTH_LOGOUT_SUCCESS` | `ADMIN_AUTH_LOGOUT_FAILURE` | `AuthService.logout`, `TokenBlacklistService.blacklistToken` |

# 입력값 / 출력값
## 입력값
- Admin register/login 요청 바디
- Logout 요청의 `Authorization: Bearer <token>`
- 요청 메타데이터: `requestId`, `clientIp`, `userAgent`, `endpoint`

## 출력값
- API 응답 포맷은 기존 유지 (`ApiResponse`)
- 서버 로그(구조화 문자열) 추가
  - 공통 필드(MVP): `event_name`, `outcome`, `actor_role`, `actor_user_id(nullable)`, `endpoint`, `http_status`, `error_code(nullable)`, `request_id`, `timestamp`
  - 보안 필드: `email_hash` 또는 마스킹 이메일, `token_fingerprint`(원문 토큰 금지)

# 수정 대상 파일
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/admin/AdminAuthService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/security/TokenBlacklistService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthController.java` (요청 메타 전달 필요 시)
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/logging/` (신규: 보안 감사 로그 유틸)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/admin/AdminAuthServiceTest.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/security/TokenBlacklistServiceTest.java` (신규)

# 비수정 대상 파일
- Frontend 전체
- DB 스키마 변경 파일
- 인증 API 응답 DTO 스펙 (`AuthResponse`, `LogoutResponse`) 구조

# 구현 단계
1. 보안 감사 로그 유틸(이벤트명/결과/필드 직렬화)을 추가한다.
2. `AdminAuthService.register`에 성공/실패 로그를 추가한다.
3. `AdminAuthService.login`에 성공/실패 로그를 추가한다.
4. `AuthService.logout`에서 호출 사용자 role이 `ADMIN`이면 `ADMIN_AUTH_LOGOUT_*` 이벤트를 기록한다.
5. `TokenBlacklistService.blacklistToken`의 무음 `catch`를 제거하고, 비즈니스 실패(`WARN`)와 시스템 실패(`ERROR`)를 분리 기록한다.
6. 민감정보 규칙을 적용한다: 비밀번호/토큰 원문 로그 금지, 이메일은 마스킹 또는 해시만 기록.
7. 단위 테스트에서 성공/실패 케이스별 로그 이벤트 생성 여부를 검증한다.

# 완료 조건
- Admin 계정 생성/로그인/로그아웃 각각에 대해 성공/실패 로그 이벤트가 구분되어 남는다.
- 로그아웃 실패 원인이 로그로 확인 가능하다(무음 실패 제거).
- 로그에 비밀번호/토큰 원문이 남지 않는다.
- 기존 API 응답 계약은 깨지지 않는다.

# 테스트 항목
1. Admin register 성공 시 `ADMIN_AUTH_REGISTER_SUCCESS` 로그가 1회 기록된다.
2. 중복 이메일 register 실패 시 `ADMIN_AUTH_REGISTER_FAILURE` + `DUPLICATE_EMAIL`가 기록된다.
3. Admin login 성공 시 `ADMIN_AUTH_LOGIN_SUCCESS` 로그가 기록된다.
4. 비밀번호 불일치/권한 불일치 login 실패 시 `ADMIN_AUTH_LOGIN_FAILURE` + 에러코드가 기록된다.
5. Admin logout 성공 시 `ADMIN_AUTH_LOGOUT_SUCCESS` 로그가 기록된다.
6. 블랙리스트 처리 실패 시 `ADMIN_AUTH_LOGOUT_FAILURE` 또는 blacklist 실패 로그가 `WARN/ERROR`로 기록된다.
7. 로그 메시지 내 토큰 원문/비밀번호 평문이 없는지 검증한다.

# 의존성 / 주의사항
- 현재 Admin 로그아웃 전용 엔드포인트는 없으므로 `/api/auth/logout` 경로에서 role 기반 분기 로그를 사용한다.
- `GlobalExceptionHandler`의 일반 경고 로그와 신규 인증 이벤트 로그가 중복되지 않도록 책임을 분리한다.
- 운영 로그 레벨 정책(`INFO/WARN/ERROR`)을 유지하고, 로컬 DEBUG 로그에 의존하지 않는다.
