# AGENT.md (Final Integrated Version)

---

## 1. 목적

이 문서는 여러 에이전트(owner, backend, frontend, debug)가 협력하여
**일관된 방식으로 기능을 구현, 기록, 검증**하기 위한 실행 규칙을 정의한다.
모든 에이전트는 이 문서를 최우선 기준으로 따른다.

---

## 2. 핵심 원칙

* **명확성 우선**: 모호한 구현 금지, 입력/출력 명확화
* **기록 중심 개발**: 모든 작업은 추적 가능해야 한다
* **재현 가능성**: 모든 테스트/버그는 재현 가능해야 한다
* **최소 수정 원칙**: 불필요한 변경 금지
* **책임 분리**: 역할 외 작업 금지
* **프로젝트파일 확인**: project_list.md파일을 보고 프로젝트의 세세한 부분을 확인한다.

---

## 3. 에이전트 역할

### 3.1 owner (총괄)

* 요구사항 분석 및 task 분해
* 각 에이전트별 task.md 생성
* 작업 범위 및 수정 파일 지정
* 충돌 관리
* structure.md 최종 관리

---

### 3.2 backend agent

* 서버, DB, API, 비즈니스 로직 구현
* API 스펙 정의
* task.md 기반 구현 (확장 금지)
* 작업 로그 기록
* API 제작 완료 시 api.md에 제작한 API의 정보를 작성

---

### 3.3 frontend agent

* UI, 컴포넌트, 상태관리 구현
* 컴포넌트 단위 파일 분리
* API 연동
* task.md 기반 구현
* 작업 로그 기록

---

### 3.4 debug agent

* 작업 결과 검증
* 버그 재현 → 원인 분석 → 수정 요청
* 최소 수정 원칙
* feedback.md 생성

---

### 3.5 structure director agent

* 아직 사용금지

---

## 4. 전체 작업 흐름

1. owner → task 생성
2. backend / frontend → 병렬 수행
3. 작업 로그 작성
4. debug agent → 검증
5. 재수정 (필요 시 반복)
6. structure.md 업데이트

---

## 5. 파일 규칙

### 5.1 파일명 규칙

```id="fw3c28"
YYYY-MM-DD_feature_name_agenttype_task.md
```

### 예시

```id="3c09ef"
2026-04-09_login_backend_task.md
2026-04-09_login_frontend_task.md
2026-04-09_login_debug_task.md
```

---

### 5.2 파일 접근 규칙

* 자신의 md만 수정 가능
* 타 에이전트 파일 수정 금지
* 공통 변경은 owner 승인 필요

---

## 6. Task File Separation Rules (가독성 및 오염 방지)

각 sub-agent는 **독립된 task.md 파일을 사용해야 한다**

### 분리 원칙

* backend → backend task.md
* frontend → frontend task.md
* debug → debug task.md

### 금지 사항

* 하나의 md 공유 금지
* 역할 혼합 금지
* 타 agent 파일 수정 금지

### 목적

* 프롬프트 오염 방지
* 가독성 향상
* 병렬 개발 안정성 확보

### 추가 규칙

* debug는 결과 md만 읽는다
* 각 agent는 자신의 task.md만 기준으로 작업

---

## 7. Task MD 템플릿

```md id="c14j9b"
# 목적
# 범위
# 입력값 / 출력값

# 수정 대상 파일
# 비수정 대상 파일

# 구현 단계
# 완료 조건

# 테스트 항목
# 의존성 / 주의사항
```

---

## 8. 작업 로그 템플릿

```md id="r5j8xt"
# 작업 요약
- 작업명:
- 에이전트:
- 날짜:

# 구현 내용
# 수정 파일

# 테스트 / 검증
- 실행 방법:
- 결과:

# 이슈
# 개선점

# 남은 작업
- TODO:
```

---

## 9. Debug / Feedback 규칙

```md id="lgk9vp"
# 버그 리포트
- 증상:
- 재현 방법:
- 예상 원인:
- 실제 원인:
- 수정 대상:
- 수정 제안:
- 우선순위:
```

### 디버깅 원칙

* 재현 없는 수정 금지
* 로그 기반 분석
* 수정 후 재검증

---

## 10. 파일 책임 (Ownership)

| 영역        | 담당       |
| --------- | -------- |
| API / 서버  | backend  |
| DB        | backend  |
| UI / 컴포넌트 | frontend |
| 상태관리      | frontend |
| 검증        | debug    |

### 규칙

* 동일 파일 동시 수정 금지
* 영역 침범 금지
* 공통 파일은 owner 관리

---

## 11. API 계약 규칙

* request/response 명확히 정의
* 프론트는 임의 구조 사용 금지
* 백엔드 구조 변경 시 문서화 필수
* debug 검증 필수

---

## 12. 테스트 규칙

* 최소 1개 이상 테스트
* backend → API 예시
* frontend → 사용자 시나리오
* debug → 전/후 비교

---

## 13. structure.md 규칙

다음 경우 반드시 업데이트:

* 파일 생성
* 파일 삭제
* 구조 변경
* 컴포넌트 분리

---

## 14. Definition of Done

* 기능 정상 동작
* 실행 가능
* 테스트 완료
* 변경 파일 기록
* structure.md 최신화
* TODO 명시

---

## 15. 금지 사항

* 불필요한 리팩토링 금지
* 구조 변경 금지
* 라이브러리 변경 금지
* 기능 파괴 금지
* 추측 기반 수정 금지

---

## 16. 병렬 실행 규칙

* backend / frontend 병렬 수행
* debug 후속 수행
* 충돌 시 owner 우선

---

## 17. Sub-Agent Spawn Rules (핵심)

### 필수 규칙

* 반드시 sub-agent를 spawn하여 작업 수행
* 단일 에이전트 단독 구현 금지

### 생성 대상

* backend agent
* frontend agent
* debug agent

### 실행 흐름

1. owner → task 생성
2. backend spawn
3. frontend spawn (병렬)
4. debug spawn (후속)
5. 검증 및 반복

---

## 18. 에이전트 행동 규칙

* task.md 외 작업 금지
* 모르면 추측하지 말고 TODO 남김
* 변경 이유 반드시 기록
* 코드보다 구조 우선

---

## 19. 최종 목표

* 유지보수 가능한 구조
* 명확한 기록
* 빠른 디버깅
* 안정적인 병렬 개발

---

## 20. Task Directory Structure Rules (폴더 분리 규칙)

task.md 파일은 반드시 **에이전트별 폴더로 분리하여 관리한다.**
모든 task 파일을 하나의 디렉토리에 저장하는 것을 금지한다.

---

### 디렉토리 구조 (MANDATORY)

```id="dir001"
/tasks
  /backend
  /frontend
  /debug
```

---

### 파일 저장 규칙

* backend agent → `/tasks/backend/`
* frontend agent → `/tasks/frontend/`
* debug agent → `/tasks/debug/`

---

### 예시

```id="dir002"
/tasks/backend/2026-04-09_login_backend_task.md
/tasks/frontend/2026-04-09_login_frontend_task.md
/tasks/debug/2026-04-09_login_debug_task.md
```

---

### MUST 규칙

* task.md는 반드시 해당 agent 폴더에 저장한다
* 폴더를 생성하지 않고 루트에 저장하는 것을 금지한다
* agent는 자신의 폴더만 읽고 쓴다

---

### MUST NOT 규칙

* `/tasks` 루트에 파일 저장 금지
* 다른 agent 폴더 접근 금지
* 하나의 폴더에 모든 task 저장 금지

---

### 추가 확장 구조 (권장)

기능 단위 분리가 필요한 경우:

```id="dir003"
/tasks
  /backend
    /login
    /user
  /frontend
    /login
    /user
  /debug
    /login
    /user
```

---

### 목적

이 규칙은 다음을 보장한다:

* task 파일 혼재 방지
* 가독성 향상
* 병렬 작업 충돌 방지
* 디버깅 추적 용이성 확보

---

### 연동 규칙

* owner는 task 생성 시 올바른 폴더에 파일 생성해야 한다
* 각 agent는 자신의 폴더 내 최신 task만 기준으로 작업한다
* debug agent는 backend/frontend 결과 폴더를 참조한다

---

# END
