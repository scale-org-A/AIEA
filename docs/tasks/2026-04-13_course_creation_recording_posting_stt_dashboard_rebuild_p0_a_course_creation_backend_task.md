# 2026-04-13 P0-A 과목 생성 백엔드 재구현 Task

## 목적
- `.txt` 관련 기능 없이 과목 생성 API를 새 계약으로 고정한다.

## 소유 범위 (병렬 안전)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/Course.java`
- 과목 생성 관련 DTO
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseServiceTest.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseControllerTest.java`
- 필요 시 `GlobalExceptionHandler`와 해당 테스트

## 비소유 범위
- `InstructorPostService`
- `AuditOrchestrator`
- 프론트 페이지/서비스
- 대시보드 집계 로직

## 핵심 규칙
- `weeklyPlanText`, `weekly_plan_*`, `.txt` 생성/저장/조회 금지
- PDF 텍스트 추출 실패가 과목 생성 실패로 이어지면 안 된다
- multipart 누락/형식 오류는 400으로 명확히 내려준다

## 구현 항목
1. `POST /api/instructor/courses` 계약 확정
   - `name` required
   - `syllabusFile` required
   - `syllabusText` optional
2. `InstructorCourseService.createCourse` 재구성
   - 과목명 검증
   - 파일 검증
   - courseCode 생성
   - PDF 텍스트 추출 베스트에포트
   - learningObjectives 파싱
   - 과목 저장
3. `Course` 엔티티에서 `weeklyPlan*` 전제 메서드 제거 또는 미사용화
4. 응답은 `courseId`, `courseCode`, `name`, `learningObjectives`, `createdAt` 중심으로 유지

## 완료 기준
- 과목 생성이 `.txt` 기능 없이 정상 동작한다
- PDF 추출 실패 시에도 과목 생성 자체는 성공한다
- 500 대신 명확한 400/validation 응답을 반환한다

## 테스트
1. 정상 PDF 업로드 시 과목 생성 성공
2. `syllabusFile` 누락 시 400 반환
3. PDF 파서 실패 시 learningObjectives가 비어도 생성 성공
4. `InstructorCourseServiceTest`
5. `InstructorCourseControllerTest`

## 진행 상태
- 2026-04-13: 병렬 분할 task 작성
