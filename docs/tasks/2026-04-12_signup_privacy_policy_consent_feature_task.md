# 회원가입 개인정보보호정책 동의 항목 추가

## 목적
회원가입 시 개인정보보호정책(개인정보 처리방침) 동의를 필수로 받아, 동의 없이 가입이 진행되지 않도록 한다.  
프론트/백엔드 모두에서 동일한 규칙을 적용해 UX 혼선을 줄이고, 서버에서 최종 검증을 보장한다.

## 범위

### Backend
- 회원가입 요청 스펙에 개인정보보호정책 동의 필드(`privacyPolicyAgreed`) 추가
- 동의 값이 없거나 `false`인 경우 회원가입 차단 및 명확한 에러코드 반환
- 사용자 엔티티에 동의 시각(`privacyPolicyAgreedAt`) 저장(감사 추적 용도)
- 기존 학생/강사 프로필 검증 및 승인 대기 로직은 유지
- 회귀 방지를 위한 `AuthServiceTest` 케이스 추가

### Frontend
- 회원가입 폼에 개인정보보호정책 동의 체크박스(필수) 추가
- 체크박스 미동의 상태에서 제출 시 즉시 에러 안내 및 요청 차단
- 회원가입 API 페이로드에 `privacyPolicyAgreed` 전달
- 서버 에러코드(동의 누락) 수신 시 사용자 친화 메시지 매핑

## 입력값 / 출력값

### 입력값
- 회원가입 폼 기본 입력값(`email`, `password`, `name`, `role`, 학생/강사 추가 정보)
- 개인정보보호정책 동의값(`privacyPolicyAgreed: boolean`)

### 출력값
- `privacyPolicyAgreed=true`: 기존 가입 플로우와 동일하게 처리
- `privacyPolicyAgreed=false` 또는 누락: 400 계열 에러 + 동의 필요 메시지 반환
- 성공 가입 시 DB에 동의 시각(`privacyPolicyAgreedAt`) 저장

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/RegisterRequest.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/user/User.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/ErrorCode.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthServiceTest.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/auth/AuthControllerTest.java` (필요 시)

### Frontend
- `FrontEnd/client/src/pages/AuthPage.tsx`
- `FrontEnd/client/src/services/authService.ts`
- `FrontEnd/client/src/services/httpError.ts` (에러 메시지 매핑 필요 시)

## 비수정 대상 파일
- 관리자 인증(`AdminAuth*`) 회원가입/로그인 로직
- 강의/Q&A/업로드/가이드라인 도메인 로직
- 학생 학제(`schoolLevel`) 분기 로직 자체의 정책 변경

## 구현 단계
1. 회원가입 API 계약에 `privacyPolicyAgreed` 필드를 추가하고, 백엔드 DTO/서비스 검증 로직에 반영한다.
2. 동의 누락/미동의 시 반환할 에러코드(예: `PRIVACY_POLICY_CONSENT_REQUIRED`)와 메시지를 정의한다.
3. 사용자 엔티티에 동의 시각 필드를 추가하고, 회원가입 성공 시 현재 시각을 저장한다.
4. 회원가입 UI에 필수 체크박스와 개인정보보호정책 확인 링크(또는 문구)를 추가한다.
5. 프론트 제출 로직에서 미동의 상태를 선차단하고, 서버 에러와 동일한 의미의 안내 문구를 표시한다.
6. `register` 요청 타입/전송 payload를 갱신하고 역할별(학생/강사) 흐름 모두에서 값이 전달되는지 확인한다.
7. 백엔드 단위 테스트와 프론트 빌드/수동 시나리오로 회귀를 검증한다.

## 완료 조건
- 회원가입 화면에서 개인정보보호정책 필수 동의 항목이 노출된다.
- 미동의 상태에서는 회원가입 요청이 프론트와 백엔드 모두에서 차단된다.
- 학생/강사 회원가입 플로우에서 기존 승인/프로필 검증 로직이 깨지지 않는다.
- 성공 가입 사용자에 대해 동의 시각이 저장된다.

## 테스트 항목
1. 학생 회원가입 + 동의 체크 시 가입 성공
2. 강사 회원가입 + 동의 체크 시 `PENDING` 응답 유지
3. 동의 미체크 상태에서 프론트 제출 차단 및 에러 메시지 노출
4. API 직접 호출에서 `privacyPolicyAgreed=false` 또는 누락 시 에러코드 반환 확인
5. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.auth.AuthServiceTest"`
6. `cd FrontEnd/client && npm run -s build`

## 의존성 / 주의사항
- 개인정보보호정책 전문(또는 링크) 위치가 아직 없다면, 체크박스 문구에 임시 안내를 넣고 정책 페이지 작업을 후속 task로 분리한다.
- 동의 여부는 법적/감사 이슈와 연결되므로 최소 동의 시각(`privacyPolicyAgreedAt`)은 저장한다.
- 기존 사용자 데이터는 신규 필드가 null이어도 로그인/사용에 영향이 없도록 읽기 경로 호환성을 유지한다.

## 진행 상태
- 2026-04-12: task 초안 작성
- 2026-04-12: backend/frontend 구현 완료
- 완료 리포트: `docs/tasks/2026-04-12_signup_privacy_policy_consent_feature_complete.md`
