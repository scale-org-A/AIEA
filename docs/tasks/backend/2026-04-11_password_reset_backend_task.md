# 목적
일반 사용자 계정의 비밀번호를 안전하게 재설정할 수 있도록 백엔드 API를 추가하고, 관리자 계정 오용을 방지한다.

# 범위
- 비밀번호 재설정 API 엔드포인트 추가
- 요청/응답 DTO 정의
- 비밀번호 암호화 저장 및 계정 조회 로직 구현
- 보안 설정에서 재설정 엔드포인트 공개 경로 처리
- 핵심 단위 테스트 추가

# 입력값 / 출력값
입력값:
- `POST /api/auth/reset-password` 요청 바디 (`email`, `newPassword`)

출력값:
- 성공 시 재설정 완료 메시지 응답
- 존재하지 않는 이메일도 동일 성공 응답(계정 존재 유추 방지)
- 관리자 계정은 응답은 성공이지만 비밀번호 변경은 미적용
- 유효성 오류(`email`, `newPassword` 형식 불일치)는 400 응답

# 수정 대상 파일
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/ResetPasswordRequest.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/ResetPasswordResponse.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/SecurityConfig.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java`

# 비수정 대상 파일
- 관리자 인증 분리 기능 파일 전체
- 강사 승인 플로우 파일 전체
- 프론트엔드 UI 컴포넌트 파일

# 구현 단계
1. `POST /api/auth/reset-password` 엔드포인트를 추가한다.
2. `ResetPasswordRequest/Response` DTO를 정의한다.
3. 이메일 기준 계정 조회 후 새 비밀번호를 인코딩하여 저장한다.
4. 관리자 계정은 재설정 대상에서 제외하여 오남용을 방지한다.
5. `SecurityConfig`에 비인증 접근 허용 경로를 추가한다.
6. `AuthServiceTest`에 성공/보호 케이스를 추가한다.

# 완료 조건
- `/api/auth/reset-password` 호출 시 일반 사용자 비밀번호가 변경된다.
- 관리자 계정은 동일 API로 호출되어도 비밀번호가 변경되지 않는다.
- 테스트 코드에서 성공/실패 핵심 시나리오가 재현된다.

# 테스트 항목
- 일반 사용자 이메일로 재설정 성공
- 존재하지 않는 이메일 요청 시 성공 응답 + 미변경
- 관리자 이메일 요청 시 성공 응답 + 미변경
- 재설정 후 새 비밀번호 로그인 가능 여부(통합 검증)

# 의존성 / 주의사항
- `PasswordEncoder` 사용 일관성 유지
- 에러코드는 프론트 메시지 매핑 가능하도록 고정
- 공개 경로 설정 시 다른 보호 엔드포인트 권한에 영향 없도록 확인
