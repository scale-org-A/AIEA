# 과목 생성 → 강좌 녹화/포스팅 → STT 프롬프트 제작/괴리율 측정 → 대시보드 반영 재구현 Task

## 배경
- 기존 과목 개설/괴리율 흐름에는 `주차별 TXT`, `weeklyPlanText`, 추가 텍스트 생성/저장 로직이 섞여 있어 실패 지점이 많다.
- 이번 작업의 목적은 기존 코드를 필요한 만큼 재사용하되, `.txt 관련 기능`은 일절 사용하지 않는 새 흐름으로 핵심 기능을 다시 고정하는 것이다.
- 기준 플로우는 아래 4단계다.
  1. 과목 생성
  2. 강좌 녹화 및 포스팅
  3. STT로 프롬프트 제작 및 괴리율 측정
  4. 대시보드 반영

## 핵심 원칙
- 기존 코드 재사용 가능
- `weeklyPlanText`, `주차별 TXT`, `.txt 파일 생성/저장/업로드/다운로드` 기능 사용 금지
- 프롬프트는 파일이 아니라, `과목 정보 + STT transcript`를 조합한 메모리 내 문자열로만 생성
- 과목 생성 성공과 괴리율 계산 성공을 서로 분리해, 어느 한 단계 실패가 앞 단계를 망치지 않게 설계
- 사용자 기준 핵심 플로우가 끊기지 않는 것을 최우선 목표로 둔다

## 목표 플로우
```text
1. 과목 생성
   -> 과목명 입력
   -> 강의계획서 PDF 업로드
   -> courseCode 생성
   -> learningObjectives / syllabusText 저장

2. 강좌 녹화 및 포스팅
   -> 생성된 과목 선택
   -> 브라우저 녹화
   -> recordingFile 업로드
   -> post / auditJob 생성

3. STT로 프롬프트 제작 및 괴리율 측정
   -> recordingFile 기준 STT transcript 생성
   -> course learningObjectives / syllabusText + transcript로 prompt 조합
   -> compliance 분석
   -> alignmentScore / gapRate / missingTopics 저장

4. 대시보드 반영
   -> 과목별 분석 결과 집계
   -> 기간별 deviation 데이터 조회
   -> 강사 대시보드에 즉시 반영
```

## 절대 포함하지 않을 기능
- `CourseWeeklyPlanService`
- `weekly_plan_text`, `weekly_plan_model`, `weekly_plan_generated_at`, `weekly_plan_generation_status` 생성/저장/조회
- `weeklyPlanText`를 기준으로 하는 프롬프트 생성
- 주차별 계획 TXT 생성
- `.txt` 파일을 따로 만들거나 저장하는 후처리

## 범위

### 1. 과목 생성
- `POST /api/instructor/courses` 계약을 새 기준으로 고정
- 입력:
  - `name` required
  - `syllabusFile` required
  - `syllabusText` optional
- 처리:
  - 과목명 검증
  - PDF 파일 검증
  - courseCode 생성
  - PDF 텍스트 추출은 베스트에포트로 수행
  - `learningObjectives` 파싱
  - 과목 저장
- 응답:
  - `courseId`
  - `courseCode`
  - `name`
  - `learningObjectives`
  - `createdAt`

### 2. 강좌 녹화 및 포스팅
- 프론트에서 과목 선택 후 녹화를 수행한다.
- 녹화 종료 후 `POST /api/instructor/posts`로 `recordingFile`을 업로드한다.
- 서버는 다음만 책임진다.
  - 과목 소유권 검증
  - 포스팅 생성
  - 분석 작업 생성
  - 업로드 파일 메타 저장
- 이 단계에서는 `.txt` 생성 로직이 없어야 한다.

### 3. STT 프롬프트 제작 및 괴리율 측정
- STT 결과 transcript를 생성한다.
- 프롬프트는 아래 순서로 구성한다.
  - `course.name`
  - `course.learningObjectives`
  - `course.syllabusText` (optional fallback)
  - `transcript`
- 괴리율 계산 기준:
  - 1순위: `learningObjectives`
  - 2순위: `syllabusText`
  - 3순위: 기본 guideline fallback
- 분석 결과 저장:
  - `alignmentScore`
  - `gapRate`
  - `missingTopics`
  - `recommendations`
  - `summary`

### 4. 대시보드 반영
- 완료된 포스팅/감사 결과를 기준으로 강사 대시보드 집계를 계산한다.
- 대시보드 데이터는 최소 아래 항목을 제공해야 한다.
  - 기간별 gap rate/deviation 추이
  - 과목별 최근 강의 분석 결과
  - 분석 완료 여부/실패 여부
- 새로고침 또는 기존 폴링/SSE 방식 중 현재 코드베이스에 맞는 방법을 재사용해도 된다.

## 백엔드 범위
- `InstructorCourseController`
- `InstructorCourseService`
- `InstructorPostController`
- `InstructorPostService`
- `AuditOrchestrator`
- `SttService`
- `ComplianceService`
- `Course`
- 필요 시 `AuditJob`, 대시보드 조회 서비스/DTO

## 프론트 범위
- `DashboardPage`
- `InstructorRecordingPage`
- `instructorService.ts`
- `instructorPostService.ts`
- 강사 대시보드 deviation 조회/표시 컴포넌트

## 데이터/스키마 원칙

### P0
- 코드에서 `weekly_plan_*` 관련 필드를 읽거나 쓰지 않는다.
- 기존 DB 컬럼은 당장 삭제하지 않아도 된다.
- 단, 새 구현은 이 컬럼들의 존재를 전제로 해서는 안 된다.

### P1
- 흐름 안정화 후 `weekly_plan_*` 컬럼 및 관련 미사용 서비스/설정을 제거한다.

## 구현 단계

### Step 1. 과목 생성 재구현
1. `InstructorCourseController`의 multipart 계약을 새 기준으로 확정한다.
2. `InstructorCourseService.createCourse`를 과목 생성 전용 흐름으로 다시 정리한다.
3. `Course` 엔티티/응답 DTO에서 `weeklyPlan*` 전제 사용을 제거한다.
4. 파일 누락/형식 오류는 400으로 명확히 내려준다.

### Step 2. 강좌 녹화/포스팅 재구현
1. 녹화 페이지에서 과목 선택과 녹화 업로드 흐름을 단순화한다.
2. `InstructorPostService.createPost`는 `courseId + recordingFile` 중심으로 동작하게 정리한다.
3. 본인 과목 소유권 검증을 고정한다.
4. 포스팅 생성 후 분석 작업이 정상 등록되는지 보장한다.

### Step 3. STT 프롬프트/괴리율 재구현
1. STT transcript 생성 경로를 고정한다.
2. 프롬프트 빌드 로직에서 `.txt`/`weeklyPlanText` 의존을 제거한다.
3. `learningObjectives -> syllabusText -> fallback` 규칙으로 guideline content를 생성한다.
4. 괴리율 계산 결과를 저장하고 재조회 가능하게 한다.

### Step 4. 대시보드 반영 재구현
1. 대시보드 deviation 조회가 최신 분석 결과를 사용하도록 정리한다.
2. 강사 UI에서 과목 생성 후 녹화/포스팅/분석 흐름으로 자연스럽게 이동되게 정리한다.
3. 분석 완료 후 대시보드 수치와 최근 포스팅 상태가 일관되게 갱신되도록 한다.

## 병렬 분할
- P0-A 과목 생성 백엔드
  - 목표: `POST /api/instructor/courses`를 `.txt` 기능 없이 새 계약으로 고정
  - 소유 범위: `InstructorCourseController`, `InstructorCourseService`, `Course`, 관련 DTO/Test
- P0-B 녹화/포스팅/STT/괴리율 백엔드
  - 목표: `recordingFile -> STT -> prompt -> gapRate` 경로를 `.txt` 의존 없이 재구성
  - 소유 범위: `InstructorPostController`, `InstructorPostService`, `AuditOrchestrator`, `SttService`, `ComplianceService`, `AuditJob`, 관련 Test
- P0-C 프론트/대시보드 플로우
  - 목표: 과목 생성 -> 녹화/포스팅 -> 상태 확인 -> 대시보드 반영 흐름을 새 계약에 맞춰 정리
  - 소유 범위: `DashboardPage`, `InstructorRecordingPage`, `instructorService.ts`, `instructorPostService.ts`, 관련 타입/컴포넌트
- P0-D 문서/검증
  - 목표: 문서와 검증 결과를 새 재구현 흐름 기준으로 일치시킴
  - 소유 범위: `docs/platform-pages-and-api.md`, `docs/project_list.md`, feedback/task 문서

## 병렬 작업 규칙
- 각 작업자는 자기 소유 범위 밖의 파일을 수정하지 않는다.
- `weeklyPlanText`, `주차별 TXT`, `.txt` 후처리 기능을 어떤 단계에서도 다시 도입하지 않는다.
- P0-B는 P0-A의 완료를 기다리지 않고 진행할 수 있어야 하며, 과목 기준 텍스트는 `learningObjectives -> syllabusText -> fallback` 계약만 신뢰한다.
- P0-C는 백엔드 내부 구현이 아니라 API 계약과 응답 필드(`courseId`, `courseCode`, `name`, `learningObjectives`, post status, deviation`)만 기준으로 작업한다.
- P0-D는 구현 파일을 수정하지 않고, 병렬 작업 결과가 정리된 뒤 마지막에 문서/검증 결과만 반영한다.

## 수정 대상 파일(예상)

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/AuditOrchestrator.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/SttService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/ComplianceService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/Course.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/job/AuditJob.java`
- 관련 DTO/Repository/Test

### Frontend
- `FrontEnd/client/src/pages/DashboardPage.tsx`
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- `FrontEnd/client/src/services/instructorService.ts`
- `FrontEnd/client/src/services/instructorPostService.ts`
- 관련 타입/컴포넌트

### Docs
- `docs/platform-pages-and-api.md`
- `docs/project_list.md`
- 관련 feedback/task 문서

## 완료 기준
- 과목 생성이 `.txt` 기능 없이 정상 동작한다.
- 강좌 녹화 후 포스팅 생성이 생성된 과목과 정상 연결된다.
- STT transcript 기반 프롬프트로 괴리율이 계산된다.
- 괴리율 결과가 강사 대시보드에 반영된다.
- 코드 어디에서도 `weeklyPlanText` 또는 주차별 TXT 생성 로직을 핵심 플로우에 사용하지 않는다.
- 관련 테스트와 프론트 빌드가 통과한다.

## 테스트 항목
1. `POST /api/instructor/courses` 정상 생성
2. PDF 추출 실패 시에도 과목 생성 자체는 성공
3. `POST /api/instructor/posts` 업로드/과목 소유권 검증
4. STT transcript 생성 후 prompt 조합 및 괴리율 계산
5. `learningObjectives`가 없을 때 `syllabusText` fallback 확인
6. 대시보드 deviation API가 최신 분석 결과를 반영하는지 확인
7. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest" --tests "com.eduaudit.be.service.audit.AuditOrchestratorTest"`
8. `cd FrontEnd/client && npm run build`

## 리스크/주의사항
- 기존 코드에 남아 있는 `weekly_plan_*` 컬럼/필드가 간접 참조되면 다시 흐름이 꼬일 수 있다.
- STT 실패와 괴리율 분석 실패는 과목 생성/포스팅 생성 실패와 분리해서 처리해야 한다.
- 대시보드 반영 시 비동기 분석 완료 시점과 조회 시점이 어긋날 수 있으므로 상태 표시가 필요하다.

## 진행 상태
- 2026-04-13: 새 재구현 task 초안 작성
## 추가 결과
- 2026-04-13: 강좌 포스팅 작성/수정 시 강사가 학습목표를 직접 여러 개 입력할 수 있도록 UI와 API를 연결했다.
- `Course.learningObjectives` 기존 필드를 유지하면서, 포스팅 생성/수정 시 선택 과목의 학습목표를 함께 갱신하도록 정리했다.
- STT와 학습목표 비교는 별도 `service/alignment` 계층으로 분리했고, 목표별 `score`, `overallAlignment`, `overallGapRate`를 `audit_result` JSON에 저장하도록 반영했다.
- 대시보드/상세 관리 화면은 새 분석 응답(`overallAlignment`, `analysisState`, 목표별 세부 score`)을 소비할 수 있게 타입과 표시 컴포넌트를 확장했다.
- 검증 결과: `BackEnd/BE` 기준 `./gradlew test` 통과, `FrontEnd/client` 기준 `npx tsc -b` 통과.

## 추가 개선점
- 현재 분석 점수는 키워드/경량 유사도 기반이라 의미적 일치보다 표면 토큰 겹침에 민감하다.
- 다음 단계에서는 형태소 분석 또는 임베딩 기반 analyzer를 같은 인터페이스에 추가해 품질을 높이는 것이 좋다.
- 과목 단위 학습목표를 포스팅마다 덮어쓰는 구조는 최소 변경에는 유리하지만, 장기적으로는 포스팅 스냅샷 분리 저장도 검토할 가치가 있다.

## �߰� ��� 2
- 2026-04-13: �л� ���� ��� ���� �α׸� �߰� �м��� ���, ���� ������ �ƴ϶� ����� ��ȭ MIME type �� `video/webm;codecs=vp9,opus` �� Spring �� ���� ������� �Ľ��ϴٰ� ������ ��ַ� Ȯ���ߴ�.
- `SafeMediaTypeResolver` ���� ��ƿ�� �߰��ؼ� codec �Ķ���Ͱ� ���Ե� MIME type �� ������ �⺻ media type ���� ����ȭ�ϵ��� �ݿ��ߴ�.
- ���� DB �����ʹ� ���� ������ �ٽ� �����ϰ�, �ű� ���ε�� ���� �������� `video/webm` �������� �����ؼ� ��� ���ɼ��� �����.

## �߰� ������ 2
- ������/÷�� �ٿ�ε� ������ content-type ���� ������ ���� �������� �����ϰ�, raw ���� normalized ���� �Բ� �α׿� ����� � �������� �� ��������.
