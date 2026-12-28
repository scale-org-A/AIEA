# 목적
강사 `녹화/포스팅` 화면의 녹화본 처리 UX를 `수정`과 `저장`으로 분리한다. `수정`은 별도 새창에서 잘라내기 후 저장하고, `저장`은 메인 화면에서 원본을 바로 저장하도록 변경한다.

# 범위
- 메인 녹화 페이지 버튼 구조를 `수정`/`저장` 2버튼으로 재구성
- `수정` 클릭 시 새창(팝업)에서 잘라내기 전용 화면으로 이동
- 새창에서 잘라내기 완료 후 `저장` 시 메인 창에 수정본 반영
- 메인 화면 `저장`은 원본 녹화본 즉시 확정
- 포스팅 제출 시 확정본(원본 또는 수정본) 업로드 규칙 유지

# 입력값 / 출력값
입력값:
- 메인 페이지의 원본 녹화 파일(`rawFile`)
- 새창 잘라내기 결과 파일(`trimmedFile`)

출력값:
- 메인 화면에 `수정` 버튼과 `저장` 버튼이 각각 분리 표시
- `수정` 버튼 클릭 시 새창에서 잘라내기 UI 동작
- 새창 저장 완료 시 메인 화면 `confirmedFile`이 수정본으로 업데이트
- `저장` 버튼 클릭 시 메인 화면 `confirmedFile`이 원본으로 업데이트

# 수정 대상 파일
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- `FrontEnd/client/src/pages/InstructorRecordingTrimWindowPage.tsx` (신규)
- `FrontEnd/client/src/routes/router.tsx`
- `FrontEnd/client/src/pages/StudentQnaCreateWindowPage.tsx` (참고 패턴)
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx` 내 트림 유틸 분리 시:
  - `FrontEnd/client/src/utils/recordingTrim.ts` (신규, 선택)

# 비수정 대상 파일
- 백엔드 API/업로드 엔드포인트
- 강사 대시보드/학생/관리자 화면
- 인증/권한 정책

# 구현 단계
1. 메인 `InstructorRecordingPage`의 현재 인라인 잘라내기 컨트롤을 `수정(새창)` / `저장(원본)` 버튼 구조로 정리한다.
2. `수정` 버튼 클릭 시 `window.open('/instructor/recording/trim-window', ...)`로 새창을 연다.
3. 메인 창에서 새창으로 원본 녹화 파일을 전달한다.
4. 새창 페이지(`InstructorRecordingTrimWindowPage`)에 잘라내기 전용 UI(미리보기, in/out, 잘라내기, 저장)를 구현한다.
5. 새창 저장 시 `window.opener.postMessage(...)`로 수정본 파일을 메인 창에 전달하고 새창을 닫는다.
6. 메인 창은 메시지를 수신해 `confirmedFile=trimmedFile`, `confirmMode='trimmed'`로 반영한다.
7. 메인 `저장` 버튼은 기존 `rawFile`을 바로 `confirmedFile`로 확정한다(`confirmMode='original'`).
8. 팝업 차단/창 닫힘/전달 실패 케이스에 대한 오류 문구를 추가한다.
9. 포스팅 제출 검증(과목 선택, 파일 사이즈 제한, 녹화중 제출 차단) 회귀가 없는지 확인한다.

# 메시지/데이터 전달 규칙
- 새창 통신은 `postMessage` 기반으로 구현한다.
- 메인 창 수신 시 `event.origin === window.location.origin` 검증을 필수로 둔다.
- 메세지 타입 예시:
  - `recording-trim-init`: 메인 -> 새창 원본 파일 전달
  - `recording-trim-saved`: 새창 -> 메인 수정본 파일 전달
  - `recording-trim-cancelled`: 새창 -> 메인 취소 알림
- 파일 전달은 `File/Blob` structured clone을 사용한다.

# 완료 조건
- 메인 화면에 `수정`과 `저장` 버튼이 분리되어 동작한다.
- `수정` 클릭 시 새창에서 잘라내기 수행 후 저장하면 메인 화면에 수정본이 반영된다.
- `저장` 클릭 시 원본이 바로 저장 완료 상태가 된다.
- 포스팅은 최종 확정본(원본/수정본)으로 정상 전송된다.
- 빌드가 통과한다.

# 테스트 항목
1. 녹화 종료 후 메인 화면에서 `수정`/`저장` 버튼 노출 확인
2. `저장` 클릭 시 원본 저장 상태(`원본 저장됨`) 즉시 반영 확인
3. `수정` 클릭 시 새창 오픈 및 잘라내기 UI 표시 확인
4. 새창에서 in/out 조정 후 저장 -> 메인에서 `수정본 저장됨` 반영 확인
5. 새창 닫기/취소 시 메인 상태가 비정상 변경되지 않는지 확인
6. 팝업 차단 브라우저에서 사용자 안내 문구 노출 확인
7. `cd FrontEnd/client && npm run -s build` 통과

# 의존성 / 주의사항
- 대용량 파일은 `localStorage/sessionStorage` 저장이 부적합하므로 파일 전달은 `postMessage` 기반으로 설계한다.
- 브라우저별 팝업 차단 정책 차이가 있으므로 `window.open` 실패(null) 처리 분기를 반드시 둔다.
- 메인/새창 모두 언마운트 시 이벤트 리스너 정리를 누락하지 않는다.
- 새창 라우트는 보호 라우트(`ProtectedRoute`) 하위에 유지해 권한 일관성을 맞춘다.

# 구현 결과 (2026-04-12)
- `수정`/`저장` 2버튼 구조를 메인 녹화 페이지에 반영했다.
- `수정` 버튼은 팝업(`/instructor/recording/trim-window`)을 열고, 팝업에서 잘라내기 후 저장 시 메인 창으로 수정본이 전달된다.
- 메인 페이지 인라인 잘라내기 UI(슬라이더/인아웃 조절/인라인 미리보기)는 제거했다.
- 메인 페이지는 원본 미리보기 + 확정본 상태(원본 저장/수정본 저장) 중심으로 단순화했다.
- 팝업 차단, 팝업 준비 신호 타임아웃, 파일 전달 실패, 파일 크기 초과 케이스에 사용자 에러 문구를 추가했다.
- 메인/팝업 메시지 수신 검증을 강화했다(세션 ID handshake, 활성 팝업 참조 확인, `File` 타입 검증).
- 기존 포스팅 제출 검증(과목 선택/녹화본 필수/용량 제한/녹화 중 제출 차단)은 유지했다.

적용 파일:
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- `FrontEnd/client/src/pages/InstructorRecordingTrimWindowPage.tsx` (신규)
- `FrontEnd/client/src/routes/router.tsx`

검증:
- `cd FrontEnd/client && npm run -s build` 통과

# 개선점
1. 메인 창에서 팝업이 수동 종료된 상태를 polling 또는 `unload` 신호로 감지해, `팝업 여는 중...` 상태를 더 빠르게 해제하면 UX가 좋아진다.
2. 팝업 `ready` 수신 실패 시 1회 자동 재시도(팝업 reopen 또는 handshake retry)를 추가하면 네트워크/브라우저 지연 상황에서 복원력이 높아진다.
3. 트리밍 유틸(`createTrimmedVideoFile` 및 보조 함수)을 공용 `utils`로 분리하면 메인/팝업 페이지 간 재사용성과 테스트 용이성이 올라간다.
