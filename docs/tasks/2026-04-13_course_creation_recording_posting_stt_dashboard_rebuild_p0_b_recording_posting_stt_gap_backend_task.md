# 2026-04-13 P0-B 녹화/포스팅/STT/괴리율 백엔드 재구현 Task

## 목적
- 녹화 업로드부터 STT, 프롬프트 조합, 괴리율 계산까지를 `.txt` 의존 없이 재구성한다.

## 소유 범위 (병렬 안전)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/AuditOrchestrator.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/SttService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/ComplianceService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/job/AuditJob.java`
- 관련 DTO/Test

## 비소유 범위
- `InstructorCourseService`
- `Course` 생성 로직 자체
- 프론트 화면
- 문서

## 핵심 규칙
- `weeklyPlanText`, `weekly_plan_*`, `.txt` 프롬프트 금지
- 프롬프트는 `course.name + learningObjectives + syllabusText + transcript` 조합으로만 만든다
- 포스팅 생성 실패와 분석 실패를 분리해서 상태를 관리한다

## 구현 항목
1. `POST /api/instructor/posts` 경로 정리
   - `courseId` 소유권 검증
   - `recordingFile` 검증
   - post / auditJob 생성
2. STT transcript 생성 경로 고정
3. guideline content 생성 규칙 고정
   - 1순위 `learningObjectives`
   - 2순위 `syllabusText`
   - 3순위 default guideline
4. 괴리율 결과 저장 및 재조회 경로 정리
5. 디버그/스냅샷에도 `.txt` 관련 내용이 개입하지 않도록 정리

## 완료 기준
- 녹화 업로드 후 분석 작업이 정상 등록된다
- STT transcript 기반 프롬프트로 괴리율이 계산된다
- `weeklyPlanText` 없이도 inspection/gap-rate 재계산이 동작한다

## 테스트
1. 포스팅 생성 시 과목 소유권 검증
2. `learningObjectives` 우선 사용 확인
3. `learningObjectives`가 없을 때 `syllabusText` fallback 확인
4. `AuditOrchestratorTest`
5. `InstructorPostServiceTest`

## 진행 상태
- 2026-04-13: 병렬 분할 task 작성
## 추가 결과
- 2026-04-13: `InstructorPostService`, `AuditOrchestrator`에 학습목표 기반 정렬 분석 경로를 추가했다.
- 새 `LearningObjectiveAlignmentService`와 `KeywordTfidfLearningObjectiveAlignmentAnalyzer`를 도입해 STT와 학습목표 비교를 백엔드 서비스 레이어로 분리했다.
- 목표가 있는 과목은 `learningObjectives` 우선으로 분석하고, 목표가 비어 있으면 기존 `ComplianceService` 경로로 fallback 하도록 하위호환을 유지했다.
- `InstructorSttInspectionResponse`에 `overallAlignment`, `analysisState`, `analysisMessage`, `keywordScore`, `similarityScore`, `matchedKeywords`를 추가했다.
- 예외 처리: 학습목표 없음, STT 없음, 텍스트 너무 짧음 상태를 `analysisState`로 반환한다.

## 추가 개선점
- 현재는 `audit_result` JSON에 분석 결과를 저장하므로 조회는 단순하지만, 장기적으로는 정규화된 분석 테이블이 있으면 집계/검색이 쉬워진다.
- 형태소 단위 토큰화가 없어 한국어 조사/어미 변화에 취약하므로 NLP 전처리 보강이 필요하다.
- 포스팅 시점의 학습목표 스냅샷을 별도 보관하면 과목 목표가 나중에 바뀌어도 과거 강의 분석 재현성이 좋아진다.

## �߰� ��� 2
- 2026-04-13: �л� ���� ��� ���� �α� `Invalid mime type "video/webm;codecs=vp9,opus"` �� �������� ������ �����߰�, ���ε� ���尪�� ��� ���� �� �� �����ϴ� ��ġ�� �����ߴ�.
- `InstructorPostService.resolveRecordingMimeType(...)` �� ���� `SafeMediaTypeResolver.normalize(...)` �� ����ؼ� �ű� ��ȭ ���� MIME type �� ����ȭ�Ѵ�.
- `StudentController`, `StudentQnaController`, `InstructorQnaController` �� `SafeMediaTypeResolver.resolve(...)` �� ����ؼ� ������ ����� ������ MIME type �� ���� �� �����ϰ� ó���Ѵ�.
- ���� ���: `./gradlew compileJava compileTestJava` ���, `./gradlew test --tests com.eduaudit.be.common.util.SafeMediaTypeResolverTest` ���.

## �߰� ������ 2
- ��������δ� `recordingMimeTypeRaw` �� `recordingMimeTypeNormalized` �� �и� �����ϸ� ������ � �м��� �� ��������.
- ��뷮 ���� UX �� ���ؼ��� ���� `Range` ��û ó���� ���̴� ���� ����.
