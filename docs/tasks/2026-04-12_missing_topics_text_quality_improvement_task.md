# 2026-04-12 핵심 미충족 주제 텍스트 품질 개선 Task

## 배경
- `핵심 미충족 주제`에 깨진 문자열이 노출되는 케이스가 확인되었다.
- 현재 플로우는 `강의계획서 텍스트 추출 -> 주차별 계획 생성 -> 감사 분석 -> missingTopics 표시`이며, 상위 단계에서 텍스트가 오염되면 하위 단계까지 전파된다.
- 특히 PDF 바이너리를 UTF-8 문자열로 직접 디코딩하는 경로가 텍스트 품질 저하 위험을 높인다.

## 목표
- 깨진 문자열/무의미 토큰이 `핵심 미충족 주제`에 노출되지 않도록 파이프라인을 개선한다.
- 어느 단계에서 품질이 깨졌는지 추적 가능한 디버깅 경로를 만든다.
- 과목 수정 시 주차 계획 재생성으로 데이터 오염 누적을 줄인다.

## 범위

### P0 (즉시)
1. PDF 텍스트 추출 로직 교체
- `InstructorCourseService.extractReadableText`의 바이너리 직접 디코딩 제거
- PDF 파서(PDFBox/Tika 등) 기반 추출로 변경
- 추출 실패 상태(`EXTRACT_FAIL`) 명시 및 fallback 연결

2. 주제 문자열 품질 게이트 도입
- `weeklyPlanText`의 `학습목표/학습주제` 품질 검증
- `checklist.topic`, `missingTopics`에 대한 가독성/문자셋/깨짐 패턴 필터링
- 기준 미달 시 체크리스트 미충족 정상 토픽으로 대체

3. UI 안전장치
- 프론트에서 품질 기준 미달 텍스트는 직접 출력하지 않고 안내 문구(`텍스트 품질 저하로 주제 표시 불가`)로 대체

### P1 (단기)
4. 감사 추적 데이터 저장/조회
- `guidelineContent`, `weeklyPlanText snapshot`, `raw auditResult` 저장
- 운영자가 원인 단계(추출/주차생성/감사응답)를 즉시 판별 가능하게 API 또는 로그 경로 제공

5. 감사 프롬프트 보강
- `깨진 텍스트 금지`, `무의미 문자열 금지`, `한국어 주제명 우선`, `불명확 항목 null 처리` 규칙 추가

### P2 (중기)
6. 과목 수정 시 주차 계획 재생성
- `PATCH /api/instructor/courses/{courseId}`에 `regenerateWeeklyPlan` 옵션 추가
- 재생성 이력/상태 필드와 연동

## 수정 대상 파일(예상)

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/course/CourseWeeklyPlanService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/prompt/AuditPromptBuilder.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/Course.java` (재생성/상태 확장 필요 시)
- `BackEnd/BE/src/main/resources/application.properties` (필요 설정 추가 시)

### Frontend
- `FrontEnd/client/src/components/instructor/GapRateDetailExplanationCard.tsx`
- `FrontEnd/client/src/components/instructor/GapRateEvidencePanel.tsx`
- `FrontEnd/client/src/pages/DashboardPage.tsx`
- `FrontEnd/client/src/pages/InstructorSttInspectionPage.tsx`

## 구현 단계
1. PDF 추출 레이어를 파서 기반으로 교체하고 실패 상태를 표준화한다.
2. 주차 계획 생성 결과에 품질 검증 함수를 추가한다.
3. 감사 응답 파싱 시 `missingTopics/checklist.topic` 품질 필터를 강화한다.
4. 프론트 표시 계층에서 비정상 문자열 노출을 차단한다.
5. 감사 디버그 스냅샷 저장/조회 경로를 추가한다.
6. 과목 수정 시 재생성 옵션과 운영 플로우를 연결한다.
7. 회귀 테스트(정상/깨짐 입력/추출 실패)를 추가한다.

## 완료 기준
- `핵심 미충족 주제`에 깨진 문자열이 노출되지 않는다.
- 깨짐 발생 시에도 사용자에게는 정상 안내 문구가 표시된다.
- 운영자는 어느 단계에서 품질이 깨졌는지 로그/데이터로 확인 가능하다.
- 과목 수정 후 주차 계획 재생성으로 데이터 최신성 유지가 가능하다.

## 테스트 항목
1. 정상 PDF 업로드 후 `missingTopics` 정상 생성 확인
2. 깨진 PDF/비정상 텍스트 입력 시 품질 게이트 동작 확인
3. `checklist.topic`/`missingTopics` 비정상 문자열 필터링 확인
4. UI에서 품질 저하 대체 문구 표시 확인
5. 감사 디버그 스냅샷 저장/조회 검증
6. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest"`
7. `cd FrontEnd/client && npm run -s build`

## 리스크/주의사항
- PDF 파서 도입 시 성능/메모리 사용량 증가 가능성
- 강의계획서 포맷 다양성으로 파싱 실패 케이스가 남을 수 있음
- 디버그 스냅샷 저장 시 개인정보 포함 여부 점검 필요

## 진행 상태
- 2026-04-12: `feedback.md` 핵심 결론 기반 task 초안 작성
- 2026-04-12: 병렬 개발용 sub-task 분할 문서 5건 생성
  - `2026-04-12_missing_topics_p0_pdf_extraction_replacement_task.md`
  - `2026-04-12_missing_topics_p0_topic_quality_gate_task.md`
  - `2026-04-12_missing_topics_p0_ui_safeguard_task.md`
  - `2026-04-12_missing_topics_p1_debug_snapshot_task.md`
  - `2026-04-12_missing_topics_p1_prompt_hardening_task.md`
- 2026-04-12: sub-agent 병렬 개발 착수 및 P0-A/P0-B/P0-C 1차 구현 반영
  - `P0-A`: PDF 추출 경로를 parser-style extractor(`SyllabusPdfExtractor`) 기반으로 교체
  - `P0-B`: `checklist.topic`/`missingTopics` 품질 게이트 및 fallback 강화
  - `P0-C`: 프론트 렌더링 품질 검사 유틸(`textQuality`) 및 대체 문구 처리 추가
  - 검증: 
    - `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest"` 통과
    - `cd FrontEnd/client && npm run -s build` 통과
- 2026-04-12: sub-agent 병렬 개발로 P1-D/P1-E 1차 구현 반영
  - `P1-D`: 디버그 스냅샷(`guideline/weeklyPlan/rawAuditResult`) 저장 + 응답(`debug`) 조회 경로 연결
  - `P1-E`: 감사 프롬프트 금지 규칙 강화 + `ComplianceService` 응답 사후 정제/재시도 보강
  - 프론트: `GapRateEvidencePanel`에 디버그 스냅샷 토글 섹션 추가
