# 목적
기존 데모(녹화/포스팅 업로드 경로)에서 이미 구현된 공통 로직을 재사용해 백엔드 중복 코드를 제거하고, 유지보수 비용을 낮춘다.

# 범위
- `UploadController`와 `InstructorPostService`에 중복된 임시 업로드 파일 저장 로직 공용화
- 공용 파일 서비스 재사용으로 경로/확장자/예외 처리 정책 일관화
- 기존 API 계약 및 응답값 유지

# 입력값 / 출력값
## 입력값
- 멀티파트 업로드 파일(`audio`, `recordingFile`)
- 생성된 job id

## 출력값
- 공용 서비스 기반 임시 파일 생성(`java.io.tmpdir/edu-audit`)
- 기존과 동일한 분석 오케스트레이션 호출 결과

# 수정 대상 파일
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/FileService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/upload/UploadController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/service/audit/**` (필요 시 신규 테스트)

# 비수정 대상 파일
- 인증/인가 도메인
- 프론트 UI/라우팅
- DB 스키마

# 구현 단계
1. `FileService`에 멀티파트 파일을 임시 저장하는 공용 메서드를 추가한다.
2. `UploadController.saveTempFile`의 중복 구현을 제거하고 공용 메서드를 사용한다.
3. `InstructorPostService.saveTempFile`의 중복 구현을 제거하고 공용 메서드를 사용한다.
4. 파일명 prefix 정책만 각 호출부에서 전달해 기존 식별성(`jobId`, `post_{jobId}`)을 유지한다.
5. 기존 동작 회귀가 없도록 관련 테스트/빌드를 수행한다.

# 완료 조건
- 업로드 임시 파일 생성 로직이 한 곳(`FileService`)에서 관리된다.
- `UploadController`, `InstructorPostService`에서 동일한 예외 처리 정책이 적용된다.
- 백엔드 테스트가 통과한다.

# 테스트 항목
1. 기존 업로드 API(`POST /api/upload`) 정상 동작
2. 기존 강사 포스팅 업로드(`POST /api/instructor/posts`) 정상 동작
3. 파일 처리 실패 시 기존 에러 코드(`FILE_PROCESSING_ERROR`) 유지

# 의존성 / 주의사항
- 경로/파일명 변경으로 외부 계약이 깨지지 않도록 기존 prefix 포맷을 유지한다.
- 비동기 오케스트레이터(`AuditOrchestrator`) 호출 시점은 변경하지 않는다.
