# 2026-04-11 Signup Approval Flow Feedback

## 기능
회원가입 승인 플로우 (학생 즉시 가입 / 강사 승인 대기 / 관리자 승인 처리)

## 최종 이슈 요약

### 1) 관리자 승인 API fallback 범위 제한 (Medium)
- 현재 프론트는 `PATCH /admin/teachers/approval` 실패 시 `404`, `405`에서만 fallback(`POST /admin/teachers/{id}/approval`)을 시도함
- 인프라 또는 프록시에서 `PATCH`를 `403`, `501` 등으로 반환하면 fallback이 동작하지 않아 승인 처리 실패 가능

보완 제안:
- fallback 조건을 `404/405`에서 `4xx/5xx 일부`로 확장하거나
- 백엔드/게이트웨이에서 `PATCH` 계약을 고정하고 fallback 제거

대상 파일:
- `FrontEnd/client/src/services/adminApprovalService.ts`

### 2) 이메일 중복확인 선검증 강제 미적용 (Low)
- 현재 회원가입은 중복확인 버튼을 누르지 않아도 제출 가능
- 최종 중복 차단은 백엔드 `DUPLICATE_EMAIL` 에러에 의존

보완 제안:
- 정책이 “중복확인 필수”라면 `emailStatus === 'available'`일 때만 회원가입 버튼 활성화
- 버튼 미실행 상태에서 제출 시 사용자 안내 메시지 추가

대상 파일:
- `FrontEnd/client/src/pages/AuthPage.tsx`
- `FrontEnd/client/src/services/authService.ts`

## 참고
- 학생 회원가입 필드(`학교/학년/반/번호`)는 이번 반영으로 추가됨
- 백엔드 타깃 테스트(`AuthService`, `AdminTeacherApprovalService`, `AdminTeacherApprovalController`)는 실행 성공 확인됨

---

## 처리 결과 (2026-04-11)

### 1) 관리자 승인 API fallback 범위 제한
- 반영 완료
- `FrontEnd/client/src/services/adminApprovalService.ts`의 fallback 조건을 `404/405` 한정에서 확장
- `PATCH /admin/teachers/approval` 실패 시 `400, 403, 404, 405, 415, 422, 500, 501, 502, 503, 504` 상태코드에서 legacy endpoint(`POST /admin/teachers/{id}/approval`) 재시도하도록 보완
- `401`은 권한 이슈로 간주하여 fallback 제외

### 2) 이메일 중복확인 선검증 강제 미적용
- 반영 완료
- `FrontEnd/client/src/pages/AuthPage.tsx`
- 회원가입 제출 전 `emailStatus === 'available'`를 필수로 강제
- 중복확인 진행 중(`checking`) 제출 시 안내 메시지 출력
- 중복확인 미완료(`idle`) 상태에서는 회원가입 버튼 비활성화 + 안내 문구 표시
- `FrontEnd/client/src/services/authService.ts`는 기존 `checkEmailDuplicate` 구현을 그대로 사용하며 추가 변경 없이 정책 적용 가능 확인

### 검증
- 프론트 빌드 검증 성공
- 실행 명령: `npm run build` (`FrontEnd/client`)
