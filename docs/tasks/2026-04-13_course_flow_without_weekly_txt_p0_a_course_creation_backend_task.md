# 2026-04-13 P0-A 과목 생성 백엔드 단순화 Task

## 목적
- 과목 생성 백엔드에서 `주차별 TXT` 생성/저장 로직을 제거하고, `과목명 + 강의계획서 PDF + 과목코드 + learningObjectives` 중심으로 단순화한다.

## 배경
- 현재 과목 생성은 PDF 처리 외에 `weeklyPlanText` 생성/저장까지 포함해 실패 지점이 많다.
- 핵심 플로우 안정화가 우선이므로, 과목 생성 책임을 최소 범위로 줄여야 한다.

## 소유 범위 (병렬 안전)
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/Course.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseController.java`
- 테스트:
  - `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseServiceTest.java`
  - `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseControllerTest.java`

## 비소유 범위
- `InstructorPostService`
- `AuditOrchestrator`
- 프론트 화면/서비스 파일
- 문서 정리

## 구현 항목
1. `createCourse`에서 `weeklyPlanResult` 생성/저장 제거
2. `Course` 엔티티의 `weekly_plan_*` 의존 코드 정리
3. PDF 검증/텍스트 추출/학습목표 파싱은 베스트에포트 유지
4. 추출 실패/빈 PDF에서도 과목 생성 자체는 가능하게 유지
5. multipart 계약(`name`, `syllabusFile`, optional `syllabusText`)을 테스트로 고정

## 완료 기준
- 과목 생성 API가 `weeklyPlanText` 없이 정상 동작한다.
- 정상 PDF로 과목 생성 성공
- PDF 추출 실패 시에도 500 없이 과목 생성 가능
- 과목 생성 응답은 `courseId`, `courseCode`, `name`, `learningObjectives`, `createdAt` 중심으로 유지

## 검증
1. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorCourseControllerTest"`

## 진행 상태
- 2026-04-13: 병렬 분할 task 생성
