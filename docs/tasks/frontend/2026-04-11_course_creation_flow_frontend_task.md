# 목적
`project_list.md` 7.2 플로우에 맞춰 강사 UI에 "과목 개설 → 과목 선택 후 녹화/포스팅" 경로를 추가한다.

# 범위
- 강사 대시보드에 과목 개설 폼(과목명 + 강의계획서 파일) 추가
- 강사 과목 목록/코드 표시
- 녹화/포스팅 페이지의 수동 `courseId` 입력을 과목 드롭다운으로 전환

# 입력값 / 출력값
## 입력값
- 강사 과목 생성 폼 입력
- 강사 과목 목록 API 응답

## 출력값
- 과목 개설 성공/실패 메시지
- 녹화 페이지 과목 선택 드롭다운

# 수정 대상 파일
- `FrontEnd/client/src/services/instructorService.ts`
- `FrontEnd/client/src/types/instructor.ts`
- `FrontEnd/client/src/pages/DashboardPage.tsx`
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`

# 비수정 대상 파일
- 인증/회원가입 페이지
- 학생 페이지 구조

# 구현 단계
1. 과목 생성/조회 API 클라이언트 함수 추가.
2. 강사 타입에 `InstructorCourse` 정의 추가.
3. 대시보드에 과목 개설 카드(폼 + 목록) 추가.
4. 녹화 페이지 `courseId` 숫자 입력을 드롭다운으로 교체하고 목록 API 연동.
5. 빌드 확인 및 메시지/상태 흐름 점검.

# 완료 조건
- 강사가 대시보드에서 과목 생성 가능
- 생성된 과목 코드/이름을 확인 가능
- 녹화 페이지에서 과목 선택 후 업로드 가능
- 프론트 빌드 성공

# 테스트 항목
1. 과목 생성 폼 검증(빈값/파일없음)
2. 과목 생성 성공 후 목록 반영
3. 녹화 페이지 드롭다운 선택 후 포스팅 요청 정상
4. `npm run build` 통과

# 의존성 / 주의사항
- 백엔드 API 계약을 임의로 가정하지 않고 실제 구현값에 맞춘다.
- 기존 녹화 UX(트리밍/저장/상태조회)는 유지한다.
