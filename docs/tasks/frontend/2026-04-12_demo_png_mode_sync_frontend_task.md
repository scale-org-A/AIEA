# 목적
프론트에서 데모 모드 판단을 백엔드 런타임 값으로 통일해, PNG 선택 가능 여부와 서버 검증 규칙을 일치시킨다.

# 범위
- Dashboard 과목 개설 업로드 accept 조건을 서버 demoMode 기준으로 변경
- 안내 문구를 서버 demoMode 기준으로 표시

# 입력값 / 출력값
- 입력값: /api/config/runtime 응답
- 출력값: 파일 업로드 입력 accept 값, 안내 문구

# 수정 대상 파일
- FrontEnd/client/src/pages/DashboardPage.tsx
- FrontEnd/client/src/services/**

# 비수정 대상 파일
- 라우팅 구조
- 디자인 시스템 전면 개편

# 구현 단계
1. runtime config API 클라이언트 함수 추가
2. Dashboard에서 runtime config 로드
3. accept 및 문구를 runtime config 기준으로 변경

# 완료 조건
- 서버 demoMode=false면 PNG 선택 불가
- 서버 demoMode=true면 PNG 선택 가능

# 테스트 항목
- 프론트 빌드 통과

# 의존성 / 주의사항
- API 실패 시 기존 에러 페이지 정책 유지
