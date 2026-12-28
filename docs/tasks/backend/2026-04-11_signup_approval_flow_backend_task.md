# 목적
회원가입 플로우를 역할 기반으로 분리하여 `STUDENT`는 즉시 가입, `INSTRUCTOR(TEACHER)`는 승인 대기(`PENDING`) 상태로 생성되도록 구현한다.

# 범위
- 회원가입/로그인/이메일중복확인 관련 백엔드 API 확장
- 강사 승인 대기 상태 및 관리자 승인/거절 처리 API 구현
- JWT 발급 조건을 승인 상태와 연동

# 입력값 / 출력값
입력값:
- `POST /api/auth/register` 요청 바디(`email`, `password`, `name`, `role`, `school`, `department`)
- `GET /api/auth/check-email?email=...`
- 관리자 승인 API 요청(`teacherId`, `action`)

출력값:
- 학생 가입 시: 기존과 동일한 인증 응답(`accessToken`, `refreshToken`, `user`)
- 강사 가입 시: `PENDING` 상태 안내 응답(토큰 미발급)
- 이메일 중복확인 시: `{ exists: boolean }`
- 관리자 승인/거절 시: 처리 결과 응답

# 수정 대상 파일
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/user/User.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/user/UserRepository.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/user/UserRole.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/RegisterRequest.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/AuthResponse.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/UserResponse.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/SecurityConfig.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/ErrorCode.java`

# 비수정 대상 파일
- 업로드/가이드라인/잡 처리 로직 전체
- Google Cloud Speech-to-Text + Gemini API 연동 서비스(`service/audit`, `service/prompt`)
- 프론트엔드 파일 전체

# 구현 단계
1. 사용자 도메인에 승인 상태 필드(`PENDING`, `APPROVED`, `REJECTED`)와 강사 부가정보(`school`, `department`)를 추가한다.
2. 회원가입 로직을 역할별로 분기한다.
3. 학생은 즉시 가입 완료 + JWT 발급, 강사는 `PENDING` 저장 + 대기 응답으로 처리한다.
4. 로그인 시 강사 `PENDING/REJECTED` 상태는 차단하고 명시적 에러코드를 반환한다.
5. `GET /api/auth/check-email` API를 추가하고 비인증 접근 허용으로 보안 설정을 갱신한다.
6. 관리자 전용 강사 승인 대기 목록 조회 API를 추가한다.
7. 관리자 전용 강사 승인/거절 처리 API를 추가한다.
8. 변경 API 스펙을 문서화한다.

# 완료 조건
- 학생 가입 후 즉시 로그인 상태(토큰 발급)로 대시보드 진입 가능
- 강사 가입 시 로그인 불가(`PENDING`) 및 안내 메시지 반환
- 관리자 승인 후 강사 로그인 가능
- 이메일 중복확인 API가 정상 동작하며 회원가입 화면에서 즉시 사용 가능

# 테스트 항목
- 학생 회원가입 성공 및 JWT 발급 확인
- 강사 회원가입 성공 및 `PENDING` 응답 확인
- `PENDING` 강사 로그인 시 차단 에러 확인
- 관리자 승인 처리 후 강사 로그인 성공 확인
- 관리자 거절 처리 후 강사 로그인 차단 확인
- 이메일 중복확인 API 200 응답 및 중복 true/false 확인

# 의존성 / 주의사항
- `spring.jpa.hibernate.ddl-auto=update` 환경에서 스키마 변경 영향 확인
- 기존 사용자 데이터의 승인 상태 기본값 마이그레이션 정책 필요
- 관리자 API는 `ROLE_ADMIN` 권한으로 제한
- 에러코드는 프론트 메시지 매핑 가능하도록 안정적으로 유지

---

# 처리 결과 (2026-04-11)
- 피드백 후속 프론트 보완 반영 완료
- 이메일 중복확인 필수 정책 적용: 회원가입 시 `emailStatus === 'available'` 상태에서만 제출 가능하도록 UI/제출 로직 동시 적용
- 미확인/확인중 상태 안내 메시지 추가로 사용자 혼선 방지
- 관련 파일: `FrontEnd/client/src/pages/AuthPage.tsx`
- `authService`는 기존 중복확인 API 파서(`checkEmailDuplicate`)를 그대로 활용하여 추가 변경 없이 동작 확인
- 검증: `FrontEnd/client`에서 `npm run build` 성공
