# 목적
관리자 인증 화면/요청을 일반 로그인/회원가입과 분리하고, 관리자 로그인 후 강사 가입 요청을 조회해 승인/거절할 수 있는 UI 흐름을 완성한다.

# 범위
- 관리자 전용 로그인/회원가입 진입 경로 추가
- 관리자 인증 API 연동 (`/api/admin/auth/*`)
- 관리자 승인 페이지와 승인/거절 액션 점검/보완
- 사용자(학생/강사) 인증 흐름과 분리된 라우팅/상태관리

# 입력값 / 출력값
입력값:
- 관리자 회원가입/로그인 폼 입력 (`email`, `password`, `name`)
- 강사 승인 페이지 액션 입력 (`teacherId`, `APPROVE|REJECT`)

출력값:
- 관리자 인증 성공 시 관리자 대시보드/승인 페이지 접근
- 승인 대기 강사 목록 렌더링
- 승인/거절 후 목록 상태 갱신 및 결과 메시지 노출

# 수정 대상 파일
- `FrontEnd/client/src/pages/AuthPage.tsx` (일반 사용자 인증 유지 + 관리자 분기)
- `FrontEnd/client/src/pages/AdminTeacherApprovalPage.tsx`
- `FrontEnd/client/src/routes/router.tsx`
- `FrontEnd/client/src/routes/ProtectedRoute.tsx`
- `FrontEnd/client/src/services/authService.ts`
- `FrontEnd/client/src/services/adminApprovalService.ts`
- `FrontEnd/client/src/stores/authStore.ts`
- `FrontEnd/client/src/types/**`
- 필요 시 `FrontEnd/client/src/components/layout/AppLayout.tsx`

# 비수정 대상 파일
- 백엔드 Java 코드 전체
- 업로드/가이드라인 화면 비즈니스 로직
- 빌드 도구 설정 파일(vite/tsconfig/eslint) 구조 변경

# 구현 단계
1. 관리자 인증 진입 경로(탭/별도 페이지)를 설계하고 일반 인증과 구분한다.
2. 관리자 회원가입/로그인 API 호출 함수를 추가한다.
3. 관리자 인증 성공 시 role 검증 후 관리자 전용 라우트로 이동시킨다.
4. 관리자 승인 페이지에서 대기 목록 로딩 및 승인/거절 액션을 연결한다.
5. 승인 처리 후 목록 재조회 또는 낙관적 업데이트를 적용한다.
6. 비관리자 접근 차단 및 에러 메시지 노출을 정리한다.
7. 기존 학생/강사 인증 플로우 회귀를 점검한다.

# 완료 조건
- 관리자 인증은 사용자 인증과 다른 엔드포인트를 사용
- 관리자 로그인 후 강사 승인 페이지 접근 가능
- 승인/거절 액션이 정상 동작하고 UI에 즉시 반영
- 일반 사용자 화면에서 관리자 전용 기능 접근 불가

# 테스트 항목
- 관리자 회원가입/로그인 성공 시나리오
- 일반 사용자 계정으로 관리자 로그인 시도 실패 시나리오
- 강사 승인 대기 목록 조회/빈 목록 처리
- 승인/거절 후 목록/상태 변경 확인
- 학생/강사 로그인 회귀 확인

# 의존성 / 주의사항
- 백엔드 관리자 인증 API 스펙과 정확히 동기화 필요
- auth store에 role 분기 로직이 혼재되지 않도록 주의
- 라우팅 보호 규칙(`ADMIN` 전용) 누락 방지
- 승인 액션 실패 시 사용자 안내 문구 명확화
