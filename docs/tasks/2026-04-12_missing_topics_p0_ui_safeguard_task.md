# 2026-04-12 P0-C UI 안전장치 Task

## 목적
- 프론트에서 비정상 `핵심 미충족 주제` 문자열이 직접 노출되지 않도록 표시 레이어 안전장치를 추가한다.

## 배경
- 백엔드 품질 게이트 이전/예외 상황에서도 사용자 화면은 안전해야 한다.
- 깨진 텍스트가 보이면 신뢰도가 급격히 떨어진다.

## 소유 범위 (병렬 안전)
- `FrontEnd/client/src/components/instructor/GapRateDetailExplanationCard.tsx`
- `FrontEnd/client/src/components/instructor/GapRateEvidencePanel.tsx`
- 필요 시:
  - `FrontEnd/client/src/utils/textQuality.ts` (신규)

## 구현 항목
1. 토픽 표시 전 프론트 품질 검사(길이/허용 문자 비율/깨짐 패턴) 추가
2. 품질 미달 시 대체 문구 출력
  - 예: `텍스트 품질 저하로 주제 표시 불가`
3. 정상 텍스트는 기존 UI 유지

## 완료 기준
- UI에서 깨진 문자열이 직접 렌더링되지 않는다.
- 정상 토픽은 기존과 동일하게 보인다.
- 상세 컴포넌트/산출근거 패널 모두 동일 정책을 사용한다.

## 검증
1. 정상 토픽 렌더링 확인
2. 깨진 토픽 입력 시 대체 문구 확인
3. `cd FrontEnd/client && npm run -s build`

## 진행 상태
- 2026-04-12: 병렬 분할 task 생성
- 2026-04-12: `textQuality` 유틸 추가 및 상세/산출근거 컴포넌트 렌더링 안전장치 반영
- 2026-04-12: `cd FrontEnd/client && npm run -s build` 통과
