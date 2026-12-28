# 과목생성 → 강좌녹화 → 포스팅 → 괴리율계산 단순화 Task

## 배경
- 현재 과목 생성 플로우에는 `강의계획서 PDF -> 텍스트 추출 -> 주차별 TXT 생성 -> 괴리율 산정 연동` 단계가 포함되어 있다.
- 이 `주차별 TXT` 기능은 PDF 품질, 텍스트 추출 품질, LLM 응답 형식, 저장 스키마까지 여러 지점을 추가로 의존하게 만들어 과목 생성 안정성을 떨어뜨리고 있다.
- 현재 우선순위는 고도화된 TXT 생성보다, 사용자가 안정적으로 `과목 생성 -> 강좌 녹화 -> 포스팅 -> 괴리율 계산`까지 끊김 없이 수행하는 핵심 플로우를 복구하는 것이다.

## 목표
- 과목 생성 시 `주차별 학습계획 TXT` 생성 기능을 제거한다.
- 과목 생성은 `과목명 + 강의계획서 파일 업로드 + 과목코드 생성 + 기본 학습목표 파싱/저장`까지만 담당한다.
- 강좌 녹화, 포스팅 생성, 괴리율 계산은 과목의 `learningObjectives` 또는 `syllabusText`를 기준으로 동작하도록 단순화한다.
- 핵심 사용자 플로우를 안정적으로 동작시키고, 500 오류 가능 지점을 줄인다.

## 제외 범위
- 주차별 TXT 재설계
- OpenAI 기반 과목 생성 보조 기능 고도화
- 과목 상세 화면의 주차별 계획 미리보기 UI

## 목표 플로우
```text
과목 생성
  -> 과목명 입력
  -> 강의계획서 PDF 업로드
  -> 과목코드 생성
  -> learningObjectives / syllabusText 저장

강좌 녹화
  -> 생성된 과목 선택
  -> 녹화 업로드

포스팅 생성
  -> 녹화 파일과 courseId 연결
  -> 본인 과목 소유권 검증
  -> 포스팅/분석 작업 생성

괴리율 계산
  -> STT transcript 생성
  -> transcript vs course learningObjectives/syllabusText 비교
  -> alignmentScore / gapRate 저장 및 표시
```

## 범위

### Backend
- `weekly_plan_text`, `weekly_plan_model`, `weekly_plan_generated_at`, `weekly_plan_generation_status` 저장/생성 로직 제거
- `CourseWeeklyPlanService` 및 관련 OpenAI course-plan 호출 제거 또는 미사용화
- `InstructorCourseService.createCourse`를 단순화
  - 입력 검증
  - PDF/파일 검증
  - PDF 텍스트 추출(베스트에포트)
  - `learningObjectives` 파싱
  - 과목 저장
- 괴리율 계산/감사 파이프라인에서 `weeklyPlanText` 의존 제거
  - `learningObjectives` 우선
  - 없으면 `syllabusText`
  - 둘 다 없으면 기존 기본 guideline 또는 최소 fallback
- STT 점검/포스팅 분석 프롬프트에서도 동일 기준 사용

### Frontend
- 과목 생성 UI에서 주차별 TXT 관련 전제 제거
- 과목 생성 성공 기준을 단순화
  - 생성 성공 시 courseCode / name / learningObjectives 표시
- 녹화/포스팅/괴리율 화면이 `weeklyPlanText` 없이도 동작하도록 보장

### Docs
- `주차별 TXT`를 전제로 한 task / feedback / 설명 문서 정리
- 이 task가 기존 `2026-04-12_syllabus_llm_weekly_txt_deviation_feature_task.md`를 사실상 대체한다는 점 명시

## 데이터/스키마 전략

### P0
- 코드에서 `weekly_plan_*` 컬럼을 더 이상 읽거나 쓰지 않도록 변경
- 기존 DB 컬럼은 즉시 삭제하지 않고 남겨둔다
  - 이유: 운영/로컬 DB 마이그레이션 리스크 최소화

### P1
- 안정화 후 `courses` 테이블의 `weekly_plan_*` 컬럼 제거 여부 결정
- 제거 시 별도 manual SQL task로 분리

## 수정 대상 파일(예상)

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/Course.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/AuditOrchestrator.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/course/CourseWeeklyPlanService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/OpenAiConfig.java` (course-plan 관련 미사용 정리 필요 시)
- `BackEnd/BE/src/main/resources/application.properties`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseServiceTest.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorPostServiceTest.java`

### Frontend
- `FrontEnd/client/src/services/instructorService.ts`
- `FrontEnd/client/src/pages/DashboardPage.tsx`
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- 괴리율 관련 표시 컴포넌트 전반

### Docs
- `docs/project_list.md`
- `docs/platform-pages-and-api.md`
- `docs/feedback/2026-04-11-course-creation-flow-feedback.md`
- `docs/tasks/2026-04-12_syllabus_llm_weekly_txt_deviation_feature_task.md`

## 구현 단계
1. 과목 생성에서 `weeklyPlanResult` 생성/저장 코드를 제거한다.
2. `Course` 엔티티/DTO/응답에서 `weekly_plan_*` 전제 코드를 정리한다.
3. 괴리율 계산 경로의 기준 텍스트를 `learningObjectives -> syllabusText -> fallback` 순으로 단순화한다.
4. 포스팅/STT 점검 로직에서 `weeklyPlanText` 우선 사용 코드를 제거한다.
5. 프론트에서 과목 생성/괴리율 화면의 주차별 TXT 전제를 제거한다.
6. 관련 테스트를 현재 단순화된 계약에 맞춰 다시 작성한다.
7. 문서와 task를 현재 플로우 기준으로 업데이트한다.

## 병렬 분할
- P0-A 과목 생성 백엔드 단순화
  - 소유 파일: `Course`, `InstructorCourseService`, `InstructorCourseController`, 관련 테스트
  - 목표: 과목 생성에서 `weeklyPlan*` 생성/저장 제거, 입력 검증/파일 처리 안정화
- P0-B 포스팅/괴리율 백엔드 단순화
  - 소유 파일: `InstructorPostService`, `AuditOrchestrator`, 관련 테스트
  - 목표: 괴리율 기준 텍스트를 `learningObjectives -> syllabusText -> fallback`으로 재정의
- P0-C 프론트 플로우 정리
  - 소유 파일: `instructorService.ts`, `DashboardPage.tsx`, `InstructorRecordingPage.tsx`, 관련 타입
  - 목표: 과목 생성/녹화/포스팅 화면에서 `weeklyPlanText` 전제 제거
- P0-D 문서/검증 정리
  - 소유 파일: `docs/project_list.md`, `docs/platform-pages-and-api.md`, feedback/task 문서
  - 목표: 설명/검증 기준을 새 플로우에 맞춰 정리하고 결과 기록

## 병렬 작업 규칙
- 각 작업자는 자기 소유 범위 밖의 파일을 수정하지 않는다.
- 공통 계약 변경이 필요하면 먼저 메인 task 문서 기준으로 합의하고, 그 다음 각 작업이 반영한다.
- `CourseWeeklyPlanService`, `OpenAiConfig`, `application.properties` 정리는 P0-A 완료 후 남는 미사용 코드 확인 뒤 별도 후속 커밋 또는 P1로 처리한다.
- P0-B는 `Course`의 `weekly_plan_*` 필드가 남아 있어도 읽지 않도록 먼저 수정하고, 필드 삭제 자체에는 의존하지 않는다.

## 완료 기준
- 과목 생성 시 주차별 TXT 생성 호출 없이도 정상 저장된다.
- 정상 PDF 업로드 시 과목 생성이 안정적으로 성공한다.
- 강좌 녹화/포스팅 생성이 생성된 과목과 정상 연결된다.
- 괴리율 계산이 `learningObjectives` 또는 `syllabusText` 기반으로 동작한다.
- 과목 생성과 괴리율 계산 플로우에서 `weeklyPlanText` 의존 코드가 제거된다.
- 관련 백엔드 테스트와 프론트 빌드가 통과한다.

## 테스트 항목
1. `POST /api/instructor/courses` 정상 생성 확인
2. PDF 추출 실패/빈 텍스트 케이스에서도 과목 생성 성공 확인
3. 녹화 업로드 시 본인 과목 선택/소유권 검증 확인
4. 포스팅 생성 후 괴리율 계산이 `learningObjectives` 기준으로 수행되는지 확인
5. `learningObjectives`가 비어 있을 때 `syllabusText` fallback 확인
6. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest"`
7. `cd FrontEnd/client && npm run build`

## 리스크/주의사항
- `weekly_plan_*` 컬럼을 즉시 삭제하면 기존 데이터/조회 코드와 충돌할 수 있으므로 단계적으로 제거한다.
- 괴리율 품질은 일부 낮아질 수 있지만, 현재 목표는 품질 고도화보다 핵심 플로우 안정화다.
- 문서/화면 일부에 `주차별 계획` 전제가 남아 있으면 혼선이 생길 수 있으니 함께 정리해야 한다.

## 진행 상태
- 2026-04-13: task 초안 작성
## 추가 결과
- 2026-04-13: 핵심 플로우를 `weeklyPlanText` 없이도 유지하는 방향으로 실제 반영을 마쳤다.
- 강좌 포스팅 작성/수정에서 강사가 직접 입력한 학습목표를 기준 데이터로 사용하도록 바뀌었다.
- 괴리율 계산은 `learningObjectives`가 있으면 그것으로, 없으면 `syllabusText`, 그것도 없으면 기존 fallback guideline을 쓰는 흐름으로 정리됐다.
- 프론트에서도 주차별 TXT 전제를 추가하지 않고, 과목/학습목표 중심으로 화면을 구성했다.

## 추가 개선점
- `weeklyPlanText` 제거는 안정화에는 유리하지만, 주차별 맥락이 필요한 과목에서는 분석 세분성이 떨어질 수 있다.
- 추후에는 단순 TXT 복귀보다는 “과목 목표 + 회차 목표”의 계층형 구조로 확장하는 편이 더 자연스럽다.

## �߰� ��� 2
- 2026-04-13: �л� ���� ��� ������ �߰� Ȯ���� ���, ������ TXT ���ſʹ� ������ ���ε�� ���� MIME type ó�� �������� �߻��� ��ֿ���.
- ���� ����/������ �帧�� ������ ä, ���� ���� MIME type ����ȭ�� ��� ���� ������ ���� ��ġ�� �ݿ��ߴ�.

## �߰� ������ 2
- ��� �帧 ������ � ��� ���� �޸� �������� �и��صθ�, ���� ȸ�� �м� �� ���� �з��� �� ��������.
