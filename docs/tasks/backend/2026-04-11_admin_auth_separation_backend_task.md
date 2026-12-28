# 목적
기존 일반 사용자 인증과 분리된 관리자 전용 인증 엔드포인트를 도입하고, 관리자 계정으로 강사 가입 요청을 조회/승인/거절할 수 있도록 백엔드 API를 안정화한다.

# 범위
- 관리자 회원가입/로그인 전용 엔드포인트 신규 구현
- 관리자 인증 로직을 일반 인증 로직과 분리
- 강사 승인 대기 목록 조회 및 승인/거절 API 점검/보완
- API 스펙 명확화 및 권한 검증 강화

# 입력값 / 출력값
입력값:
- `POST /api/admin/auth/register` 요청 바디 (`email`, `password`, `name`)
- `POST /api/admin/auth/login` 요청 바디 (`email`, `password`)
- `GET /api/admin/teachers/pending` (관리자 토큰)
- `PATCH /api/admin/teachers/approval` 요청 바디 (`teacherId`, `action`)

출력값:
- 관리자 인증 성공 시 JWT 응답 (`accessToken`, `refreshToken`, `user.role=ADMIN`)
- 강사 승인 목록 응답 (`pending teachers`)
- 강사 승인/거절 처리 결과 응답

# 수정 대상 파일
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/**` (일반 인증 영향 최소 범위 조정)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/admin/**` (admin auth + teacher approval)
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/SecurityConfig.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/user/**`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/ErrorCode.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/admin/**`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/**` (필요 시)

# 비수정 대상 파일
- 업로드/가이드라인/오디트 비즈니스 로직
- 프론트엔드 UI 코드 전체
- Google Cloud Speech-to-Text + Gemini API 관련 서비스

# 구현 단계
1. 관리자 전용 인증 컨트롤러/서비스를 분리 구현한다.
2. 관리자 회원가입은 `ADMIN` 역할로만 생성되도록 제한한다.
3. 관리자 로그인은 `ADMIN` 계정만 허용하고 일반 사용자와 명확히 분리한다.
4. 보안 설정에서 admin auth 경로와 admin API 경로의 접근 권한을 재정의한다.
5. 강사 승인 API(`pending`, `approval`)를 관리자 인증 흐름과 일치시킨다.
6. 권한 오남용 케이스(비관리자 접근, 잘못된 action)를 에러코드로 명확히 반환한다.
7. 핵심 시나리오 테스트를 추가/수정한다.

# 완료 조건
- 관리자 회원가입/로그인이 일반 인증 엔드포인트와 분리되어 동작
- 관리자 로그인으로만 강사 승인 API 접근 가능
- 강사 승인 대기 목록 조회 및 승인/거절이 정상 동작
- 비관리자 접근 시 403 또는 정의된 에러 반환

# 테스트 항목
- 관리자 전용 회원가입 성공/실패 케이스
- 관리자 전용 로그인 성공/실패 케이스
- `GET /api/admin/teachers/pending` 권한 검증
- `PATCH /api/admin/teachers/approval` 승인/거절 처리 검증
- 비관리자 토큰으로 admin API 접근 시 차단 확인

# 의존성 / 주의사항
- 기존 `AuthService` 동작 회귀 방지
- JWT role claim이 `ADMIN`인지 일관성 확인
- 프론트 계약(`PATCH /api/admin/teachers/approval`)과 경로/payload 동기화
- 기존 DB 사용자 데이터(role/approvalStatus)와 충돌 여부 확인

---

# 처리 결과 (2026-04-11)
- 관리자 강사 승인 처리 프론트 fallback 안정성 보완 완료
- `PATCH /admin/teachers/approval` 실패 시 fallback 범위를 확장하여 프록시/인프라의 메서드 차단 케이스(`403`, `501` 등)에서도 legacy endpoint 재시도 가능
- fallback 대상 상태코드: `400, 403, 404, 405, 415, 422, 500, 501, 502, 503, 504` (`401` 제외)
- 관련 파일: `FrontEnd/client/src/services/adminApprovalService.ts`
- 검증: `FrontEnd/client`에서 `npm run build` 성공
