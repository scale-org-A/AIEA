# 2026-04-13 P0-D 문서/검증 정리 Task

## 목적
- `주차별 TXT` 제거 이후 실제 제품 플로우와 문서/task/feedback를 일치시키고, 검증 결과를 남긴다.

## 배경
- 구현이 단순화되어도 문서에 이전 전제가 남아 있으면 이후 개발자가 다시 잘못된 방향으로 수정할 수 있다.
- 병렬 작업 후 결과를 하나로 묶는 정리 단계가 필요하다.

## 소유 범위 (병렬 안전)
- `docs/project_list.md`
- `docs/platform-pages-and-api.md`
- `docs/feedback/2026-04-11-course-creation-flow-feedback.md`
- `docs/tasks/2026-04-12_syllabus_llm_weekly_txt_deviation_feature_task.md`
- 현재 메인 task:
  - `docs/tasks/2026-04-13_course_flow_without_weekly_txt_task.md`

## 비소유 범위
- 백엔드/프론트 구현 파일

## 구현 항목
1. 문서에서 `weeklyPlanText`/주차별 TXT를 핵심 전제로 설명한 부분 정리
2. `project_list.md` 플로우를 현재 기준으로 업데이트
3. API 문서에서 과목 생성/괴리율 기준 설명을 현재 구현과 맞춤
4. 최종 테스트/빌드 결과를 feedback 문서에 반영

## 완료 기준
- 문서가 실제 구현 플로우와 어긋나지 않는다.
- 후속 개발자가 메인 task와 sub-task만 읽고 바로 구현 범위를 파악할 수 있다.

## 검증
1. backend/frontend 작업 결과를 기준으로 문서 상충 여부 확인
2. feedback 문서에 PASS/미검증/리스크가 명확히 기록됨

## 진행 상태
- 2026-04-13: 병렬 분할 task 생성
