# 2026-04-12 P0-A PDF 추출 교체 Task

## 목적
- 강의계획서 PDF 텍스트를 바이너리 UTF-8 직접 디코딩하지 않고, 파서 기반으로 안정적으로 추출한다.

## 배경
- 현재 `InstructorCourseService.extractReadableText`는 PDF 바이너리를 문자열로 해석해 깨진 텍스트 유입 위험이 있다.
- 상위 단계(`weeklyPlanText`, `missingTopics`) 품질 저하의 근본 원인으로 연결된다.

## 소유 범위 (병렬 안전)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- 필요 시 신규 유틸:
  - `BackEnd/BE/src/main/java/com/eduaudit/be/service/course/SyllabusPdfExtractor.java`
- 테스트:
  - `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseServiceTest.java`

## 구현 항목
1. PDF 파서(PDFBox/Tika 중 선택) 도입 및 텍스트 추출 유틸 구현
2. 추출 실패/빈 결과 처리 표준화
3. 기존 `extractReadableText` 경로 제거 또는 파서 경유로 대체
4. 추출 실패 시 fallback 동작 유지 검증

## 완료 기준
- PDF 텍스트 추출이 파서 기반으로 동작한다.
- 깨진 바이너리 패턴이 대량 유입되지 않는다.
- 과목 생성이 실패하지 않고 fallback 경로를 유지한다.

## 검증
1. 정상 PDF에서 의미 있는 텍스트 추출 확인
2. 손상 PDF/텍스트 없음 PDF에서 fallback 동작 확인
3. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest"`

## 진행 상태
- 2026-04-12: 병렬 분할 task 생성
- 2026-04-12: `InstructorCourseService` PDF 추출 경로를 `SyllabusPdfExtractor`로 교체
- 2026-04-12: `InstructorCourseServiceTest` 보강 및 통합 테스트 통과
