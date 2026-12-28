# [대체됨] 강의생성 시 PDF → LLM 주차별 TXT 생성 + 괴리율 산정 연동 Task

## 상태
- 2026-04-13 기준 이 task는 `docs/tasks/2026-04-13_course_flow_without_weekly_txt_task.md`로 대체되었다.
- 현재 우선순위는 `주차별 TXT` 고도화보다 `과목 생성 -> 강좌 녹화 -> 포스팅 -> 괴리율 계산` 핵심 플로우 안정화다.
- 아래 내용은 배경 기록용으로만 유지한다.

## 배경
- 현재 과목 생성 시 강의계획서에서 `learningObjectives`를 규칙 기반으로 추출하고 있다.
- 괴리율 산정은 과목 학습목표(또는 기본 가이드라인)에 의존해, 주차 맥락이 약한 경우 정확도가 떨어질 수 있다.
- 요구사항: 강의 생성 시 PDF를 LLM으로 정리해 `주차별 학습목표/학습주제 TXT`를 만들고, 괴리율 산정 시 해당 TXT를 기준으로 사용한다.

## 목표
- 과목 생성 시 강의계획서 PDF 내용으로부터 `주차별 학습계획 TXT`를 자동 생성한다.
- 생성된 TXT를 과목 기준 산정 근거로 저장하고, 감사(괴리율) 계산 및 STT 점검 프롬프트에 공통 반영한다.
- 기존 규칙 기반 `learningObjectives`는 폴백으로 유지한다.

## 범위

### Backend
- 과목 생성 플로우에 LLM 기반 주차 요약 단계 추가
- `Course`에 주차 요약 TXT 저장 필드 추가
- 감사 파이프라인(`AuditOrchestrator`)의 과목 기반 guideline 생성 시 주차 TXT 우선 사용
- STT 점검 프롬프트(`InstructorPostService.inspectStt`)도 동일 TXT를 우선 사용
- 모델/토큰/타임아웃/재시도 설정을 `application.properties`로 외부화
- 단위 테스트 및 서비스 레벨 회귀 테스트 추가

### Frontend
- 필수 변경 없음 (선택: 과목 상세/수정 화면에서 생성된 TXT 미리보기 제공)

## 데이터/스키마 변경
- `courses` 테이블에 컬럼 추가
  - `weekly_plan_text` (`TEXT`, nullable)
  - `weekly_plan_model` (`VARCHAR`, nullable)
  - `weekly_plan_generated_at` (`TIMESTAMP`, nullable)
  - `weekly_plan_generation_status` (`VARCHAR`, nullable, 예: `SUCCESS|FAILED|FALLBACK`)
- 수동 SQL 스크립트 추가
  - `BackEnd/BE/src/main/resources/db/manual/2026-04-12-course-weekly-plan-text.sql`

## LLM 출력 규격(TXT)
- 목적: 사람이 읽기 쉽고, 이후 guideline 파서가 안정적으로 읽을 수 있는 구조화 텍스트
- 저장 형식 예시:

```txt
과목명: 자료구조
총 주차: 15

1주차
- 학습목표: 자료구조의 필요성과 분류를 설명한다.
- 학습주제: 추상자료형, 시간복잡도 기초

2주차
- 학습목표: 선형 자료구조의 동작 원리를 이해한다.
- 학습주제: 배열, 연결리스트
```

- 주차별 최소 필드
  - `학습목표` 1개 이상
  - `학습주제` 1개 이상

## 구현 대상(예상)
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/Course.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/AuditOrchestrator.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/OpenAiConfig.java`
- `BackEnd/BE/src/main/resources/application.properties`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseServiceTest.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/service/audit/AuditOrchestratorTest.java` (신규 또는 확장)

## 세부 작업 항목
1. `Course` 엔티티에 주차 TXT 관련 필드를 추가한다.
2. `InstructorCourseService.createCourse`에서 PDF 텍스트 추출 후 LLM 요약을 호출한다.
3. LLM 응답을 TXT 규격으로 정규화/검증한다.
4. 저장 시 `weekly_plan_text` 및 생성 메타(model/time/status)를 함께 기록한다.
5. LLM 실패 시 기존 `learningObjectives` 규칙 추출 결과를 기반으로 fallback TXT를 생성한다.
6. `AuditOrchestrator.loadCourseGuidelineContent`에서 `weekly_plan_text`를 우선적으로 guideline으로 변환한다.
7. `InstructorPostService.buildInspectionSyllabusContent`도 동일 우선순위(`weekly_plan_text` > `learningObjectives` > `syllabusText`)를 적용한다.
8. 설정 키를 추가한다.
   - `openai.course-plan.model` (예: `gpt-4.1-mini`)
   - `openai.course-plan.temperature`
   - `openai.course-plan.timeout-ms`
9. 테스트를 추가해 성공/실패/fallback 경로를 검증한다.

## 괴리율 산정 연동 원칙
- 괴리율 계산의 근거 텍스트는 과목별 `weekly_plan_text`를 1순위로 사용한다.
- `weekly_plan_text`가 없으면 기존 `learningObjectives` 기반 guideline을 사용한다.
- 둘 다 없으면 현재 기본 guideline 폴백을 유지한다.

## 완료 기준
- 과목 생성 직후 `weekly_plan_text`가 저장된다(성공 시).
- 감사 작업에서 과목 기반 guideline에 주차별 목표/주제가 반영된다.
- STT 점검 프롬프트에서도 동일 주차 TXT 기준이 노출된다.
- LLM 실패 시에도 과목 생성이 실패하지 않고 fallback 경로로 동작한다.
- 관련 테스트가 통과한다.

## 테스트 항목
1. 정상 PDF 업로드 시 `weekly_plan_text` 저장 여부 확인
2. LLM 응답 포맷 불량 시 정규화/검증 처리 확인
3. LLM 실패 시 fallback TXT 생성 및 상태(`FALLBACK`) 확인
4. 감사 파이프라인이 `weekly_plan_text` 우선 사용되는지 확인
5. STT 점검 프롬프트가 `weekly_plan_text` 우선 노출되는지 확인
6. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest" --tests "com.eduaudit.be.service.audit.AuditOrchestratorTest"`

## 리스크/주의사항
- 과목 생성 API 지연 증가 가능성: 동기 호출 시 타임아웃 관리 필요
- 비용 증가: 강의계획서 길이에 따라 토큰 사용량 증가
- 품질 편차: PDF 텍스트 추출 품질 저하 시 LLM 요약 품질도 하락 가능
- 운영 안정성: LLM 호출 실패 시 fallback 경로가 반드시 보장되어야 함

## 진행 상태
- 2026-04-12: task 초안 작성
