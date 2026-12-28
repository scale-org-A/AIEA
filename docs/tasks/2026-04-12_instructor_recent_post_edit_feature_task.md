# 강사 포스팅 전체 수정 + 강좌 CRUD 확장 기능 구현

## 목적
강사 대시보드에서 포스팅 수정 기능을 `제목만 수정`에서 `전체 메타 수정(제목/내용/과목)`으로 확장하고, 현재 누락된 강좌 `Update/Delete`를 추가해 강사 강좌 관리 기능을 CRUD 수준으로 완성한다.

## 범위

### Backend
- 포스팅 상세 조회 API 추가: `GET /api/instructor/posts/{postId}`
- 상세 응답에 편집 초기값 포함
  - `postId`, `title`, `content`, `courseId`, `status`, `createdAt`, `updatedAt`
- 기존 수정 API(`PATCH /api/instructor/posts/{postId}`)를 전체 메타 수정 용도로 유지
  - `title`, `content`, `courseId` 동시 수정 지원
- 강좌 수정 API 추가: `PATCH /api/instructor/courses/{courseId}`
  - 수정 대상: `name` (필수), `syllabusText` (선택)
- 강좌 삭제 API 추가: `DELETE /api/instructor/courses/{courseId}`
- 강좌 수정/삭제 모두 본인 소유 과목 검증 적용
- 강좌 삭제 시 연관 데이터(포스팅/수강신청) 존재 정책을 명확히 정의하고 일관된 에러 반환
- 포스팅 상세조회/수정 + 강좌 수정/삭제 테스트 추가

### Frontend
- `최근 업로드 작업` 카드 버튼 라벨을 `제목 수정`에서 `수정`으로 변경
- 인라인 제목 수정 UI를 제거하고, `수정` 클릭 시 전용 편집 화면으로 이동
- 편집 화면에서 제목/내용/과목을 모두 수정 가능하도록 폼 구성
- 저장 시 `updateInstructorPost(postId, { title, content, courseId })` 호출
- 대시보드 `내 과목 목록`에서 과목별 `수정/삭제` 액션 제공
- 과목 수정 폼(모달 또는 페이지)에서 과목명 변경 가능
- 과목 삭제 시 확인 다이얼로그 + 성공 시 목록 즉시 반영
- 유효성/오류/로딩 상태를 포스팅/과목 폼 각각에서 명확히 표시

## 입력값 / 출력값

### 입력값
- 대시보드 최근 업로드 항목의 `postId`
- 포스팅 상세 데이터(`title`, `content`, `courseId`)
- 강사 과목 목록(`courseId`, `name`, `courseCode`)
- 수정/삭제 대상 과목의 `courseId`

### 출력값
- 대시보드 버튼 라벨: `수정`
- 수정 버튼 클릭 시 포스팅 편집 페이지 진입
- 편집 페이지에서 제목/내용/과목 수정 후 저장 가능
- 강사 과목 목록에서 과목명 수정 및 과목 삭제 가능
- 저장/삭제 완료 시 대시보드 기준 최신 데이터로 반영

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/dto/InstructorPostDetailResponse.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseController.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/dto/InstructorCourseUpdateRequest.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/dto/InstructorCourseUpdateResponse.java` (신규)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorPostServiceTest.java` (필요 시)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseServiceTest.java` (필요 시)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/InstructorCourseControllerTest.java` (필요 시)

### Frontend
- `FrontEnd/client/src/pages/DashboardPage.tsx`
- `FrontEnd/client/src/pages/InstructorPostEditPage.tsx` (신규)
- `FrontEnd/client/src/routes/router.tsx`
- `FrontEnd/client/src/services/instructorService.ts`
- `FrontEnd/client/src/types/instructor.ts` (필요 시)
- `FrontEnd/client/src/components/instructor/CourseEditDialog.tsx` (신규, 선택)

### 문서
- `docs/platform-pages-and-api.md` (포스팅 상세조회 + 강좌 수정/삭제 API 반영)

## 비수정 대상 파일
- 학생/관리자 화면
- 인증/인가 정책
- 녹화본 트림/업로드 파이프라인
- Q&A 도메인

## 구현 단계
1. 백엔드에 `GET /api/instructor/posts/{postId}` 상세 조회를 추가하고, 본인 소유 포스팅 검증을 적용한다.
2. 상세 조회 DTO를 정의해 편집 폼 초기값(`title`, `content`, `courseId`)을 제공한다.
3. 프론트 서비스에 `fetchInstructorPostDetail(postId)`를 추가한다.
4. 라우터에 포스팅 편집 페이지 경로(예: `/instructor/posts/:postId/edit`)를 추가한다.
5. `DashboardPage`에서 기존 인라인 제목 수정 상태/버튼을 제거하고 `수정` 버튼 클릭 시 편집 페이지로 이동시킨다.
6. `InstructorPostEditPage`를 구현해 상세 데이터와 과목 목록을 로드하고, 제목/내용/과목 수정 폼을 구성한다.
7. 저장 시 `PATCH /api/instructor/posts/{postId}` 호출 후 성공 시 대시보드로 복귀하고 목록 갱신 상태를 보장한다.
8. 백엔드에 `PATCH /api/instructor/courses/{courseId}`와 `DELETE /api/instructor/courses/{courseId}`를 추가한다.
9. 강좌 수정/삭제 모두 과목 소유권 검증과 입력값 검증(공백 과목명 등)을 적용한다.
10. 강좌 삭제 시 연관 포스팅/수강신청 존재 정책(삭제 차단 또는 선행 정리)을 확정하고 코드/에러메시지에 반영한다.
11. 프론트 서비스에 `updateInstructorCourse`, `deleteInstructorCourse`를 추가한다.
12. 대시보드 과목 목록에 과목별 `수정`/`삭제` 액션과 확인 UX를 추가한다.
13. 과목 수정/삭제 성공 시 목록을 재조회하거나 로컬 상태를 안전하게 갱신한다.
14. API 문서와 테스트를 업데이트해 회귀를 점검한다.

## 완료 조건
- 강사 대시보드의 포스팅 버튼 텍스트가 `수정`으로 표시된다.
- 수정 버튼 클릭 시 포스팅 편집 화면으로 이동한다.
- 편집 화면에서 제목/내용/과목을 모두 수정하고 저장할 수 있다.
- 강사 과목 목록에서 과목명 수정과 과목 삭제가 가능하다.
- 과목 삭제 정책(연관 데이터 존재 시 처리 방식)이 문서/코드/메시지로 일치한다.
- 본인 소유가 아닌 포스팅/과목은 조회/수정/삭제가 차단된다.

## 테스트 항목
1. 대시보드 `최근 업로드 작업`에서 버튼 라벨이 `수정`으로 노출되는지 확인
2. `수정` 클릭 시 편집 화면 이동 + 기존 제목/내용/과목 초기값 표시 확인
3. 제목/내용/과목 변경 후 저장 성공 및 대시보드 반영 확인
4. 제목 공백/내용 공백/잘못된 과목 선택 시 유효성 에러 확인
5. 과목 수정에서 과목명 변경 성공 및 목록 반영 확인
6. 과목 수정에서 공백 과목명 입력 시 유효성 에러 확인
7. 과목 삭제 확인 후 성공 시 목록 제거 확인
8. 연관 데이터가 있는 과목 삭제 시 정책대로 차단/처리되는지 확인
9. 타인 과목/포스팅 접근 시 에러 처리 확인
10. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest"`
11. `cd FrontEnd/client && npm run -s build`

## 의존성 / 주의사항
- 현재 요구사항의 “포스팅 전체 수정” 범위는 API가 지원하는 메타 필드(`title`, `content`, `courseId`) 기준으로 정의한다.
- 녹화본 파일/첨부파일 재업로드까지 포함한 수정은 별도 API 설계(멀티파트 PATCH/버전 관리)가 필요하므로 본 작업 범위에서 제외한다.
- 과목 삭제는 기존 기능(포스팅 조회, 수강신청, 강의 진입)에 영향을 줄 수 있으므로 연관 데이터 정책을 먼저 합의해야 한다.
- 저장/삭제 완료 후 대시보드 반영 방식(재조회/낙관적 갱신)은 하나로 통일해 상태 불일치를 방지한다.

## 진행 상태
- 2026-04-12: task 초안 작성
- 2026-04-12: 강좌 CRUD 확장 범위 추가
