# 2026-04-11 Admin Auth Activity Log Interface

## 목적
Admin 계정용 페이지에서 인증/로그인/로그아웃 감사 로그를 조회할 수 있는 간단한 인터페이스를 구현한다.

## 범위
- 기존 백엔드 `GET /api/admin/auth-logs` API를 활용한 로그 조회
- 관리자 대시보드에 로그 페이지 연결
- 로그 필터링(역할, 성공/실패, 이벤트명) 및 페이징 UI 제공
- 로그 항목은 `eventName`, `outcome`, `actorRole`, `actorUserId`, `errorCode`, `endpoint`, `requestId`, `createdAt` 위주로 표시

## 수정 대상
- `FrontEnd/client/src/types/index.ts`
- `FrontEnd/client/src/services/adminAuthLogService.ts` (신규)
- `FrontEnd/client/src/pages/AdminAuthLogPage.tsx` (신규)
- `FrontEnd/client/src/routes/router.tsx`
- `FrontEnd/client/src/components/layout/AppLayout.tsx`
- `FrontEnd/client/src/pages/DashboardPage.tsx`

## 구현 단계
1. 프론트엔드 타입 정의 추가
2. `apiClient` 기반으로 `/admin/auth-logs` 조회 서비스 구현
3. 관리자 전용 로그 페이지 컴포넌트 구현
4. 관리자 네비게이션 및 대시보드 카드 링크 연결
5. 동작 확인: `ADMIN` 로그인을 통해 `/admin/auth-logs`에 접근, 로그 목록/필터/페이징 확인

## 완료 조건
- 관리자 역할로 로그인 후 로그 페이지 진입 가능
- 감사 로그 목록이 정상 조회되어 테이블에 출력됨
- 역할/결과/이벤트명 필터가 동작함
- 기존 대시보드와 관리자 네비게이션에 로그 페이지 링크가 추가됨

## 예상 미구현점
- 서버 측 검색어 부분 일치/자동 완성 기능은 구현하지 않음
- 로그 상세 페이지 링크는 추가하지 않음
- 로그 저장 시점/필드 구조 변경은 서버에서 별도 개선 필요
