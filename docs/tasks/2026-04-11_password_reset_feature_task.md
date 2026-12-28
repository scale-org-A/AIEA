# 비밀번호 재설정 기능 구현

## 목적
로그인 실패 사용자(비밀번호 분실)가 서비스 접근을 복구할 수 있도록, 로그인 화면에서 시작되는 비밀번호 재설정 플로우를 프론트/백엔드에 구현한다.

## 범위

### Backend
- `POST /api/auth/reset-password` 엔드포인트 구현
- `ResetPasswordRequest`, `ResetPasswordResponse` DTO 추가
- 이메일 기반 사용자 조회 및 비밀번호 암호화 업데이트
- `SecurityConfig`에 재설정 경로 공개 접근 허용
- `AuthServiceTest`에 재설정 시나리오 테스트 추가

### Frontend
- `AuthPage`에 `비밀번호를 잊으셨나요?` 링크 추가
- `/auth/reset` 페이지(`PasswordResetPage`) 구현
- `authService.resetPassword` API 함수 추가
- 라우터에 `/auth/reset` 등록

## 입력값 / 출력값

### Backend - `POST /api/auth/reset-password`
**입력:**
- Request Body: `email`, `newPassword`

**출력:**
```json
{
  "success": true,
  "data": {
    "message": "비밀번호가 재설정되었습니다. 새 비밀번호로 로그인해주세요."
  }
}
```

### Frontend - `resetPassword()`
**입력:**
- `email`, `newPassword`

**출력:**
- 성공 메시지 반환 후 화면 안내
- 실패 시 에러 메시지 반환

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/ResetPasswordRequest.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/ResetPasswordResponse.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/SecurityConfig.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java`

### Frontend
- `FrontEnd/client/src/pages/AuthPage.tsx`
- `FrontEnd/client/src/pages/PasswordResetPage.tsx`
- `FrontEnd/client/src/routes/router.tsx`
- `FrontEnd/client/src/services/authService.ts`

## 비수정 대상 파일
- 관리자 인증 분리 관련 파일
- 강사 승인 플로우 파일
- 업로드/가이드라인/AI 감사 기능 파일

## 구현 단계
1. 백엔드 재설정 API/DTO/서비스 로직을 구현한다.
2. 관리자 계정 비밀번호 재설정 요청 차단 규칙을 반영한다.
3. 보안 설정에 공개 접근 경로를 등록한다.
4. 프론트 재설정 페이지와 서비스 함수를 구현한다.
5. 로그인 페이지 링크 및 라우팅을 연결한다.
6. 단위 테스트 및 빌드로 동작을 확인한다.

## 완료 조건
- 로그인 화면에서 재설정 페이지 진입 가능
- 재설정 API 호출 시 일반 사용자 비밀번호가 변경됨
- 관리자 계정은 비밀번호가 변경되지 않음
- 테스트/빌드 검증이 통과함

## 테스트 항목
1. `/auth` → `비밀번호를 잊으셨나요?` 클릭 → `/auth/reset` 이동
2. 정상 이메일 + 새 비밀번호 제출 → 성공 메시지 확인
3. 재설정 후 새 비밀번호 로그인 성공 확인
4. 관리자 이메일 제출 → 응답은 성공이지만 비밀번호 미변경 확인
5. 미존재 이메일 제출 → 응답은 성공(계정 존재 유추 방지) 확인
6. `AuthServiceTest` 재설정 테스트 통과 확인
7. 프론트 빌드(`npm run build`) 성공 확인

## 의존성 / 주의사항
- 비밀번호 저장 시 `PasswordEncoder` 사용 필수
- API 응답 포맷은 기존 `ApiResponse` 규약 유지
- 보안 공개 경로 추가 시 다른 인증 정책에 영향 없도록 확인
