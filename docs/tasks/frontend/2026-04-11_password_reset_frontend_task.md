# 목적
로그인 화면에서 비밀번호 재설정 경로를 제공하고, 사용자가 `/auth/reset` 페이지에서 새 비밀번호를 설정할 수 있도록 프론트 플로우를 구현한다.

# 범위
- 로그인 화면 재설정 링크 추가
- 비밀번호 재설정 페이지 신규 구성
- 재설정 API 연동 함수 추가
- 라우팅 연결 및 사용자 피드백 메시지 처리

# 입력값 / 출력값
입력값:
- 로그인 페이지 링크 클릭
- 재설정 폼 입력 (`email`, `newPassword`, `confirmPassword`)

출력값:
- 성공 시 완료 메시지 표시 후 로그인 화면 복귀 유도
- 실패 시 사용자 친화적 에러 메시지 표시

# 수정 대상 파일
- `FrontEnd/client/src/pages/AuthPage.tsx`
- `FrontEnd/client/src/pages/PasswordResetPage.tsx`
- `FrontEnd/client/src/routes/router.tsx`
- `FrontEnd/client/src/services/authService.ts`

# 비수정 대상 파일
- 관리자 승인 화면 관련 파일
- 대시보드/업로드 기능 파일
- 백엔드 Java 코드

# 구현 단계
1. `AuthPage`에 `비밀번호를 잊으셨나요?` 링크를 추가한다.
2. `PasswordResetPage`를 생성하고 입력/검증/제출 흐름을 구현한다.
3. `authService.resetPassword` API 함수를 추가한다.
4. 라우터에 `/auth/reset` 경로를 등록한다.
5. 성공/실패 상태 메시지와 제출 중 UI 상태를 정리한다.

# 완료 조건
- 로그인 화면에서 재설정 페이지로 이동 가능하다.
- 재설정 폼 제출 시 백엔드 API가 정상 호출된다.
- 성공/실패 안내가 명확히 노출된다.

# 테스트 항목
- 링크 클릭 시 `/auth/reset` 이동 확인
- 유효한 입력으로 재설정 성공 메시지 확인
- 비밀번호 불일치 시 프론트 검증 메시지 확인
- 존재하지 않는 이메일 입력 시 실패 메시지 확인

# 의존성 / 주의사항
- API 에러 메시지 표준 포맷(`ApiResponse`) 파싱 유지
- 비밀번호 정책(길이/복잡도)과 UI 검증 규칙 동기화
- 라우팅 추가 시 기존 `/auth` 플로우 회귀 여부 확인
