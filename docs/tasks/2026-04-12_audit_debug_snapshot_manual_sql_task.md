# 2026-04-12 Audit Debug Snapshot Manual SQL

## 배경
- `audit_jobs`에 감사/재산출 디버그 스냅샷 3종 컬럼을 추가했습니다.
- 운영 DB가 `ddl-auto=validate` 또는 수동 스키마 관리인 경우, 아래 SQL을 선적용해야 합니다.

## 적용 SQL (PostgreSQL)
```sql
ALTER TABLE audit_jobs
    ADD COLUMN IF NOT EXISTS debug_guideline_content TEXT,
    ADD COLUMN IF NOT EXISTS debug_weekly_plan_text TEXT,
    ADD COLUMN IF NOT EXISTS debug_audit_result_raw TEXT;
```

## 검증
```sql
SELECT
  debug_guideline_content,
  debug_weekly_plan_text,
  debug_audit_result_raw
FROM audit_jobs
ORDER BY id DESC
LIMIT 5;
```

## 롤백 SQL
```sql
ALTER TABLE audit_jobs
    DROP COLUMN IF EXISTS debug_guideline_content,
    DROP COLUMN IF EXISTS debug_weekly_plan_text,
    DROP COLUMN IF EXISTS debug_audit_result_raw;
```
