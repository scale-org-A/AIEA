# 목적
Admin 인증 감사로그 기능을 운영 추적 수준으로 강화한다. 특히 보안 필터 체인 실패(`UNAUTHORIZED/FORBIDDEN/INVALID_TOKEN/BLACKLISTED_TOKEN`) 이벤트와 `request_id` 자동 주입을 포함해 로그 누락 구간을 제거한다.

# 범위
- Security 필터 체인에서 발생하는 인증/인가 실패 감사로그 추가
- `request_id` 생성/전파 필터 신규 도입
- 기존 Admin 인증 로그(`REGISTER/LOGIN/LOGOUT`)와 중복/충돌 없이 로그 체계 정리
- 감사로그 저장 필드 확장 필요 시 최소 범위 반영

# 입력값 / 출력값
## 입력값
- 보호 API 요청(정상/만료 토큰/무효 토큰/권한 부족)
- 요청 헤더(`Authorization`, `X-Request-Id`, `User-Agent`, `X-Forwarded-For`)

## 출력값
- 감사로그 이벤트 추가
  - `AUTH_UNAUTHORIZED`
  - `AUTH_FORBIDDEN`
  - `AUTH_INVALID_TOKEN`
  - `AUTH_BLACKLISTED_TOKEN`
- 모든 감사로그에 `request_id`가 일관되게 기록됨(헤더 없으면 서버 생성 UUID)

# 수정 대상 파일
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/SecurityConfig.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/security/JwtAuthenticationFilter.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/logging/SecurityAuditLogger.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/` (신규: request id filter)
- `BackEnd/BE/src/test/java/com/eduaudit/be/config/**` (필요 시 신규)
- `BackEnd/BE/src/test/java/com/eduaudit/be/security/**` (필요 시 수정/추가)

# 비수정 대상 파일
- Frontend 전체
- DB 마이그레이션 파일(스키마 변경은 별도 task)

# 구현 단계
1. `request_id` 강제 생성 필터를 추가한다. (`X-Request-Id` 없으면 UUID 생성 후 request attribute + MDC 주입)
2. `SecurityAuditLogger`에 필터 레벨 이벤트 전용 메서드를 추가한다.
3. `authenticationEntryPoint`에서 `AUTH_UNAUTHORIZED` 이벤트를 `WARN`으로 기록한다.
4. `accessDeniedHandler`에서 `AUTH_FORBIDDEN` 이벤트를 `WARN`으로 기록한다.
5. `JwtAuthenticationFilter`에서 토큰 파싱 실패 케이스를 분기해 `AUTH_INVALID_TOKEN` 또는 `AUTH_BLACKLISTED_TOKEN`을 기록한다.
6. 기존 `ADMIN_AUTH_*` 이벤트와 중복 기록되지 않도록 책임 경계를 정리한다.
7. 단위/통합 테스트로 이벤트명, `request_id`, 민감정보 미노출을 검증한다.

# 완료 조건
- 보안 필터 레벨 실패가 감사로그로 남는다.
- `request_id` 누락(`-`) 비율이 0에 수렴한다.
- 비밀번호/토큰 원문은 로그에 노출되지 않는다.
- 기존 응답 계약(`UNAUTHORIZED`, `FORBIDDEN` JSON 포맷)은 유지된다.

# 테스트 항목
1. 토큰 없이 보호 API 접근 시 `AUTH_UNAUTHORIZED`가 기록된다.
2. 권한 없는 role 접근 시 `AUTH_FORBIDDEN`이 기록된다.
3. 무효 토큰 접근 시 `AUTH_INVALID_TOKEN`이 기록된다.
4. 블랙리스트 토큰 접근 시 `AUTH_BLACKLISTED_TOKEN`이 기록된다.
5. `X-Request-Id` 없이 요청해도 로그에 생성된 `request_id`가 기록된다.
6. `X-Request-Id`를 전달하면 동일 값이 로그에 기록된다.
7. 감사로그 메시지에 평문 토큰/비밀번호가 없는지 검증한다.

# 의존성 / 주의사항
- 현재 워크스페이스는 백엔드 컴파일 오류가 존재하므로(로그 기능 외 도메인 시그니처 불일치), 본 task 착수 전 빌드 베이스라인 정합성 확인이 필요하다.
- `GlobalExceptionHandler` 경고 로그와 감사로그의 중복 기록 정책을 명확히 정한다.
