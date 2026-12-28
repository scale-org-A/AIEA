# 목적
관리자 감사로그 UI를 실제 운영 경로에 연결하고, 조회/검색/UX를 개선해 로그 탐색 효율을 높인다.

# 범위
- `AdminAuthLogPage` 라우팅/네비게이션 연결
- 타입 정의 정합성 복구(`AuthAuditLogItem`, `AuthAuditLogListResponse`, `ApprovalStatus` 등)
- 검색 조건 확장(`request_id`, `endpoint`, 시간 범위)
- 테이블 UX 개선(상태 배지, 복사 버튼, 빈 상태/에러 메시지 개선)

# 입력값 / 출력값
## 입력값
- 관리자 로그 조회 API 응답(`GET /api/admin/auth-logs`)
- 필터 조건(role, outcome, eventName, requestId, endpoint, from, to, page, size)

## 출력값
- 관리자에서 접근 가능한 로그 페이지(`/admin/auth-logs`)
- 조건 검색 + 페이징 + 개선된 테이블 UX

# 수정 대상 파일
- `FrontEnd/client/src/routes/router.tsx`
- `FrontEnd/client/src/components/layout/AppLayout.tsx`
- `FrontEnd/client/src/pages/DashboardPage.tsx`
- `FrontEnd/client/src/pages/AdminAuthLogPage.tsx`
- `FrontEnd/client/src/services/adminAuthLogService.ts`
- `FrontEnd/client/src/types/index.ts`
- `FrontEnd/client/src/types/approval.ts` (타입 export 정리 필요 시)

# 비수정 대상 파일
- 백엔드 비즈니스 로직
- 인증 응답 계약

# 구현 단계
1. `types` 인덱스를 정리해 누락된 export로 인한 빌드 오류를 해결한다.
2. 라우터에 `/admin/auth-logs` 경로를 등록하고, 관리자 권한 네비게이션 링크를 연결한다.
3. 대시보드의 로그 카드에서 실제 로그 페이지로 이동하도록 연결한다.
4. `AdminAuthLogPage`에 `request_id`, `endpoint`, 시간 범위 필터를 추가한다.
5. 결과 컬럼을 배지 스타일(성공/실패)로 개선하고 `request_id` 복사 버튼을 추가한다.
6. 빈 상태/에러 메시지를 사용자 행동 유도형 문구로 개선한다.
7. 페이지네이션 상태(총 건수, 현재 범위) 표시를 보강한다.

# 완료 조건
- 관리자 로그인 후 메뉴/대시보드에서 로그 페이지 진입 가능
- 검색 조건(role/outcome/event/request_id/endpoint/time range)이 동작
- `npm run build` 기준 타입 오류 없이 빌드 성공
- 로그 페이지 UX 개선 사항(배지/복사/빈 상태)이 반영

# 테스트 항목
1. 관리자 계정에서만 `/admin/auth-logs` 접근 가능
2. 필터 조합 변경 시 API query param이 기대대로 전송됨
3. `request_id` 복사 버튼 동작 확인
4. 결과 성공/실패 배지 스타일이 올바르게 표시됨
5. 데이터 없음/오류 상황 메시지가 정상 노출됨
6. 프론트 빌드(`npm run build`)가 성공함

# 의존성 / 주의사항
- 현재 프론트는 로깅 기능 외 타입/서비스 export 누락으로 빌드 실패 상태다. 본 task에서 함께 정합성을 복구한다.
- 백엔드가 신규 필터 파라미터를 미지원하면 프론트는 graceful fallback(조건 미적용 경고) 처리한다.
