# 목적
기존 녹화/포스팅 데모 페이지에서 중복된 클라이언트 오류 파싱 코드를 공용 유틸로 통합해 프론트 유지보수성을 높인다.

# 범위
- `InstructorRecordingPage` 내 로컬 HTTP 에러 파싱 함수 제거
- 기존 공용 유틸(`extractHttpErrorMessage`) 재사용
- 사용자 노출 메시지/동작은 기존과 동일 유지

# 입력값 / 출력값
## 입력값
- 업로드/상태조회 실패 시 Axios 에러 객체

## 출력값
- 공용 에러 파서 기반의 일관된 메시지 노출
- 페이지 동작 동일(녹화/포스팅/상태조회 흐름 유지)

# 수정 대상 파일
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- `FrontEnd/client/src/services/httpError.ts` (필요 시 타입 보강)

# 비수정 대상 파일
- 백엔드 API 계약
- 녹화 UX 구조(버튼/단계/트리밍)

# 구현 단계
1. `InstructorRecordingPage`에 공용 에러 파서 import 적용
2. 로컬 `HttpError` 타입/`extractErrorMessage` 중복 구현 제거
3. submit/status 조회 에러 메시지 경로를 공용 유틸로 교체
4. 프론트 빌드로 타입/번들 회귀를 확인한다.

# 완료 조건
- 페이지 내 중복 에러 파싱 코드가 제거된다.
- 빌드가 성공한다.
- 사용자에게 보이는 실패 메시지 품질이 기존과 동일 이상이다.

# 테스트 항목
1. 업로드 실패 시 fallback 메시지 노출 확인
2. 상태 조회 실패 시 fallback 메시지 노출 확인
3. `npm run build` 통과

# 의존성 / 주의사항
- 공용 에러 파서가 기대하는 응답 구조(`error.message`)와 현재 백엔드 응답 형식을 맞춰야 한다.
