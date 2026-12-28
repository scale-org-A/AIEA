# 2026-04-12 P1-D 감사 추적 스냅샷 Task

## 목적
- `missingTopics` 품질 이슈 발생 시 단계별 원인(추출/주차생성/감사응답)을 빠르게 추적할 수 있게 한다.

## 배경
- 현재는 운영 중 이슈 발생 시 어떤 단계에서 텍스트가 오염됐는지 확인이 어렵다.

## 소유 범위 (병렬 안전)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/AuditOrchestrator.java`
- 필요 시 신규 DTO/조회 API
- 필요 시 수동 SQL:
  - `BackEnd/BE/src/main/resources/db/manual/*`

## 구현 항목
1. 디버그 스냅샷 저장 범위 정의
  - `guidelineContent`
  - `weeklyPlanText snapshot`
  - `raw auditResult`
2. 저장 정책(길이 제한/민감정보 마스킹/보존기간) 수립
3. 운영 조회 경로(API 또는 관리자 로그) 제공

## 완료 기준
- 재산출 결과에서 어떤 단계가 문제인지 추적 가능하다.
- 저장 데이터가 과도하게 커지지 않도록 제한 정책이 적용된다.
- 개인정보/민감정보 노출 리스크가 통제된다.

## 검증
1. 정상 요청에서 스냅샷 저장 확인
2. 오류 케이스에서 단계별 데이터 추적 가능 여부 확인
3. 관련 서비스/컨트롤러 테스트 보강

## 진행 상태
- 2026-04-12: 병렬 분할 task 생성
- 2026-04-12: sub-agent 병렬 구현 반영
  - `AuditJob`에 디버그 스냅샷 컬럼 3종 추가
  - `AuditOrchestrator`/`InstructorPostService.recalculateGapRate`에서 스냅샷 저장 연결
  - `InstructorSttInspectionResponse.debug` 확장으로 조회 경로 제공
  - `InstructorPostServiceTest`에 스냅샷 저장/길이 제한/제어문자 제거 검증 추가
  - 운영용 수동 SQL 문서: `2026-04-12_audit_debug_snapshot_manual_sql_task.md`
