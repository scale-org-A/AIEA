# 버그 리포트
- 증상: 프론트에서는 PNG 선택 가능하지만 서버에서 강좌 생성이 실패함
- 재현 방법:
  1. 프론트 개발모드에서 강좌 개설 화면 진입
  2. `.png` 강의계획서 선택
  3. 과목 개설 요청 시 서버에서 INVALID_FILE_TYPE 반환
- 예상 원인: 데모 모드 기준 불일치(프론트는 dev=true를 데모로 간주, 서버는 app.demo-mode만 기준)
- 실제 원인: 프론트/백엔드 데모 모드 소스 분리로 인해 선택 가능 확장자와 서버 검증 규칙 불일치
- 수정 대상:
  - FrontEnd/client/src/pages/DashboardPage.tsx
  - FrontEnd/client/src/services/instructorService.ts
  - BackEnd/BE/src/main/java/com/eduaudit/be/api/config/**
- 수정 제안:
  - 서버 runtime config API 추가(`/api/config/runtime`)
  - 프론트 업로드 accept/문구를 서버 `demoMode` 값 기준으로 통일
- 우선순위: HIGH
