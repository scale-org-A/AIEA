# 2026-04-12 회원가입 개인정보보호정책 동의 항목 추가 완료

## 작업 요약
- 작업명: 회원가입 개인정보보호정책 동의 필수화
- 에이전트: Backend Sub-Agent + Frontend Sub-Agent + Owner
- 날짜: 2026-04-12
- 상태: 완료

## 구현 내용

### Backend
1. 회원가입 요청 DTO 확장
- `RegisterRequest`에 `privacyPolicyAgreed(Boolean)` 필드 추가

2. 동의 필수 검증 추가
- `AuthService.register`에서 `privacyPolicyAgreed != true`이면 `PRIVACY_POLICY_CONSENT_REQUIRED` 예외 반환

3. 동의 이력 저장
- `User` 엔티티에 `privacyPolicyAgreedAt(LocalDateTime)` 필드 추가
- 회원가입 성공 시 `LocalDateTime.now()` 저장

4. 에러코드 확장
- `ErrorCode`에 `PRIVACY_POLICY_CONSENT_REQUIRED` 추가

5. 단위 테스트 보강
- `AuthServiceTest`의 회원가입 요청 생성자 인자 반영
- 동의 미체크 시 실패 케이스 추가
- 가입 성공 시 `privacyPolicyAgreedAt` 저장 검증 추가

### Frontend
1. 회원가입 UI 보강
- `AuthPage`에 `개인정보보호정책 동의(필수)` 체크박스 추가

2. 제출 전 검증 추가
- 미동의 상태에서 회원가입 제출 차단
- 에러 메시지: `개인정보보호정책에 동의해야 회원가입할 수 있습니다.`

3. API 요청 확장
- `authService.register` 타입에 `privacyPolicyAgreed: boolean` 추가
- 회원가입 요청 payload에 동의값 전달

## 주요 변경 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/RegisterRequest.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/user/User.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/ErrorCode.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java`

### Frontend
- `FrontEnd/client/src/pages/AuthPage.tsx`
- `FrontEnd/client/src/services/authService.ts`

## 테스트 / 검증

### Backend
- 실행 명령:
  - `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.auth.AuthServiceTest"`
- 결과:
  - `BUILD SUCCESSFUL`

### Frontend
- 실행 명령:
  - `cd FrontEnd/client && npm run -s build`
- 결과:
  - `vite build` 성공

## 개선점
1. 동의 버전 추적 추가
- 현재는 동의 시각만 저장하므로, 정책 개정 이력 대응을 위해 `privacyPolicyVersion` 필드 저장을 권장한다.

2. 정책 본문 접근성 개선
- 체크박스 문구만으로는 정책 확인 경로가 약하므로, 전용 정책 페이지/모달과 명시적 링크 제공이 필요하다.

3. 관리자 감사 조회 연계
- 향후 관리자 화면에서 회원의 정책 동의 시각/버전을 조회 가능하게 하면 법적 대응 및 CS 처리 속도를 높일 수 있다.
