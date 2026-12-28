# 목적
데모 모드 기준을 백엔드 단일 소스로 통일하여, 데모에서만 PNG 강의계획서 업로드가 안정적으로 동작하게 한다.

# 범위
- 런타임 데모 모드 조회 API 추가
- 강의계획서 파일 검증은 기존 규칙 유지 (PDF 기본, demo=true일 때 PNG 허용)

# 입력값 / 출력값
- 입력값: 없음(GET 설정 조회)
- 출력값: demoMode(boolean)

# 수정 대상 파일
- BackEnd/BE/src/main/java/com/eduaudit/be/api/**
- BackEnd/BE/src/main/java/com/eduaudit/be/config/** (필요 시)
- BackEnd/BE/src/test/java/com/eduaudit/be/**

# 비수정 대상 파일
- 인증/권한 핵심 로직
- DB 스키마

# 구현 단계
1. Runtime config API 추가
2. 데모 모드 값 반환 DTO/서비스 추가
3. 단위 테스트 추가

# 완료 조건
- 프론트가 서버 demoMode를 조회 가능
- 기존 PNG 허용 규칙과 충돌 없음

# 테스트 항목
- demoMode true/false 값 반환 검증

# 의존성 / 주의사항
- 최소 수정 원칙 준수
