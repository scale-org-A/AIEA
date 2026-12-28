# 2026-04-12 괴리율 세부사항(재산출 옆) 컴포넌트 기능 Task

## 배경
- 현재 괴리율 재산출 페이지는 `재산출` 액션과 결과 수치가 분리되어 있어, 사용자가 "왜 이 괴리율이 나왔는지"를 즉시 확인하기 어렵다.
- 기존 산출근거 패널은 페이지 중하단에 있어, 재산출 직후 빠르게 원인을 확인하는 용도로는 동선이 길다.

## 목표
- `지금 다시 재산출` 버튼 옆에 `세부사항` 액션을 추가한다.
- `세부사항`에서 괴리율의 계산 근거를 요약해서 즉시 확인할 수 있게 한다.
- 상세 데이터가 없을 때도 이해 가능한 폴백 문구를 제공한다.

## 범위

### Frontend
- 신규 컴포넌트 추가(예시): `GapRateDetailExplanationCard`
  - 괴리율 계산식: `100 - overallScore = gapRate`
  - 준수 판정(compliance), 종합 점수(overallScore)
  - 체크리스트 충족 수 / 전체 수
  - 미충족 주제 개수 및 상위 항목
  - 요약(summary)
- `InstructorSttInspectionPage`의 헤더 버튼 영역에 `세부사항` 토글 버튼 추가
- 토글 상태에 따라 헤더 하단에 세부사항 컴포넌트를 펼쳐 표시
- `DashboardPage`의 `괴리율 재산출` 버튼 옆에도 `세부사항` 토글 버튼 추가
- 대시보드에서 재산출 성공 시 응답 근거를 postId별로 캐시해 즉시 세부사항 렌더링

## 수정 대상 파일
- `FrontEnd/client/src/components/instructor/GapRateDetailExplanationCard.tsx` (신규)
- `FrontEnd/client/src/pages/InstructorSttInspectionPage.tsx`
- `FrontEnd/client/src/pages/DashboardPage.tsx`

## 구현 단계
1. 세부사항 컴포넌트를 생성한다.
2. 계산식/충족도/누락주제/요약을 안전하게 렌더링한다.
3. 페이지에 토글 상태를 추가하고 버튼을 재산출 옆에 배치한다.
4. 토글 시 세부사항 컴포넌트를 헤더 하단에 표시한다.
5. 로딩/데이터없음 폴백 문구를 반영한다.

## 완료 기준
- 재산출 버튼 옆에서 `세부사항` 토글이 동작한다.
- 사용자가 괴리율 계산식과 핵심 근거를 즉시 확인할 수 있다.
- 데이터가 비어 있어도 UI가 깨지지 않는다.

## 테스트 항목
1. 세부사항 버튼 클릭 시 패널 열림/닫힘 확인
2. `overallScore`/`gapRate` 존재 시 계산식 노출 확인
3. 체크리스트/누락 주제/요약 데이터 렌더링 확인
4. 데이터 없음/로딩 중 폴백 문구 확인
5. `cd FrontEnd/client && npm run -s build`

## 진행 상태
- 2026-04-12: task 초안 작성
- 2026-04-12: `세부사항 보기` 토글 버튼을 `재산출` 버튼 옆에 추가
- 2026-04-12: `GapRateDetailExplanationCard` 컴포넌트 구현 및 페이지 헤더 하단 연동 완료
- 2026-04-12: `DashboardPage` 최근 업로드 작업 카드의 `괴리율 재산출` 옆에 `세부사항` 토글 추가
- 2026-04-12: 재산출 응답을 postId별 캐시로 보관해 대시보드에서 세부사항 즉시 열람 가능하게 반영
- 2026-04-12: `cd FrontEnd/client && npm run -s build` 통과
