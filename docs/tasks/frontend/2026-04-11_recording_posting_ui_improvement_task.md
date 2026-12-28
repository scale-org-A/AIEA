# 목적
강사 페이지 상단 메뉴에서 `녹화/포스팅`을 비노출로 유지하고, 향후 재오픈 시 필요한 개선 항목을 정리한다.

# 범위
- 강사 상단 메뉴에서 `녹화/포스팅` 제거
- `/instructor/recording` 기능 코드는 유지(직접 라우트 정책은 추후 결정)
- 현재 녹화/트림/포스팅 UX의 개선 포인트 정의
- 백엔드 연계(STT 상태)와 맞물리는 프론트 후속 작업 정의

# 입력값 / 출력값
## 입력값
- 현재 구현된 `InstructorRecordingPage`
- 과목 개설 연계 규칙(과목 없으면 녹화 불가)

## 출력값
- 우선순위가 포함된 개선 작업 목록

# 수정 대상 파일
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- `FrontEnd/client/src/services/instructorPostService.ts`
- `FrontEnd/client/src/components/layout/AppLayout.tsx`
- `FrontEnd/client/src/routes/router.tsx`

# 비수정 대상 파일
- 인증/관리자 기능
- 학생 화면

# 구현 단계
1. 강사 메뉴에서 `녹화/포스팅` 항목을 제거한다.
2. 기능 재오픈 시 필요한 UX 개선 항목을 백로그로 정리한다.
3. STT 재활성화 시점과 UI 상태표시 개선 작업을 연결한다.

# 완료 조건
- 강사 메뉴에서 `녹화/포스팅`이 노출되지 않음
- 개선 항목이 우선순위(P1/P2/P3)로 분류되어 추적 가능
- 기능 제거/복구 이력과 충돌 없이 현재 동선 유지

# 테스트 항목
1. 강사 로그인 시 상단 `녹화/포스팅` 메뉴 비노출
2. `npm run build` 통과

# 의존성 / 주의사항
- STT는 현재 백엔드에서 임시 비활성화 상태이므로, 프론트 문구를 실제 상태와 일치시켜야 한다.
- UX 개선 시 기존 포스팅 요청 파라미터(`title`, `content`, `courseId`, `recordingFile`)는 유지한다.

# 개선점 우선순위
- P1: 과목 미개설/조회실패 상태 UX 통합(배너 + CTA)
- P1: 포스팅 이후 상태 표시를 polling 중심에서 SSE 수신 구조로 확장
- P2: 트림 실패 원인 메시지 세분화(권한/코덱/브라우저 미지원)
- P2: 트림 완료본/원본 선택 상태를 더 명확한 카드 형태로 개선
- P3: 모바일 레이아웃에서 편집 컨트롤(슬라이더/버튼) 터치 영역 최적화
