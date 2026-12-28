# 2026-04-13 P0-B 포스팅/괴리율 백엔드 단순화 Task

## 목적
- 포스팅 생성과 괴리율 계산에서 `weeklyPlanText` 의존을 제거하고, 기준 텍스트를 `learningObjectives -> syllabusText -> fallback` 순으로 단순화한다.

## 배경
- 현재 괴리율 계산/점검 프롬프트 일부는 과목 생성 시 추가된 `weeklyPlanText`를 우선 사용한다.
- 이 의존을 제거해야 과목 생성 단순화와 충돌 없이 핵심 플로우를 안정화할 수 있다.

## 소유 범위 (병렬 안전)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/AuditOrchestrator.java`
- 테스트:
  - `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorPostServiceTest.java`
  - 필요 시 Audit 관련 테스트

## 비소유 범위
- `Course`, `InstructorCourseService`, `InstructorCourseController`
- 프론트 과목 생성/녹화 UI
- 문서 정리

## 구현 항목
1. guideline/inspection 기준 텍스트에서 `weeklyPlanText` 우선 사용 제거
2. `learningObjectives` 우선 사용
3. `learningObjectives`가 없으면 `syllabusText`
4. 둘 다 없으면 최소 fallback 텍스트 사용
5. 기존 포스팅 생성/소유권 검증/괴리율 계산 회귀 방지

## 완료 기준
- 포스팅/괴리율 계산이 `weeklyPlanText` 없이 동작한다.
- 정상 포스팅 생성/괴리율 계산 회귀 없음
- 비어 있는 `learningObjectives` 케이스에서도 `syllabusText` fallback 동작

## 검증
1. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest"`

## 진행 상태
- 2026-04-13: 병렬 분할 task 생성
## 추가 결과
- 2026-04-13: 포스팅/괴리율 백엔드에 학습목표 직접 입력 저장과 STT 비교 분석을 추가했다.
- `createPost`, `updatePost`, `recalculateGapRate`가 모두 학습목표 기반 흐름을 처리하게 바뀌었다.
- 기존 `weeklyPlanText` 의존 대신 실제 과목의 `learningObjectives`를 우선 사용하며, 비어 있을 때만 `syllabusText`/fallback으로 내려간다.
- `KeywordTfidfLearningObjectiveAlignmentAnalyzerTest`를 추가했고, 전체 백엔드 `./gradlew test`도 통과했다.

## 추가 개선점
- 점수 편차가 보수적으로 나와 실제 체감보다 낮을 수 있으므로 threshold와 가중치는 운영 데이터로 다시 튜닝할 필요가 있다.
- 향후 임베딩/LLM analyzer를 붙이려면 analyzer 선택 전략과 비용 제어 정책을 함께 도입하는 것이 좋다.

## �߰� ��� 2
- 2026-04-13: �л� ���� endpoint ���� �α׿��� `Invalid mime type "video/webm;codecs=vp9,opus"` �� Ȯ����, ��ȭ ���ε� MIME type ������ ��� ���� ������ �Բ� �����ߴ�.
- `SafeMediaTypeResolver` ��ƿ�� codec �Ķ���Ͱ� ���Ե� `video/webm` �迭 MIME �� ������ ÷�� MIME �� fallback ������ ���·� �����ϵ��� �ݿ��ߴ�.
- ���� ���: `./gradlew compileJava compileTestJava` ���, `./gradlew test --tests com.eduaudit.be.common.util.SafeMediaTypeResolverTest` ���.

## �߰� ������ 2
- `recordingMimeTypeRaw` �� `recordingMimeTypeNormalized` �� �и� �����ϸ� � �м��� ��� ������ �� ��������.
