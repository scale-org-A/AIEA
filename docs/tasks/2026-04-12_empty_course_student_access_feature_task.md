# 빈 강의 과목 학생 접근 기능 구현

## 목적
강사가 과목을 개설했지만 아직 강의(포스팅/영상)를 업로드하지 않은 상태에서도, 승인된 학생이 해당 과목 페이지에 진입할 수 있도록 학생 강좌 접근 플로우를 보완한다.

## 범위

### Backend
- 승인된 수강 과목 목록 API가 강의 0건 과목도 반환하도록 수정
- 과목 상세/포스팅 API가 강의 0건일 때도 정상 응답(빈 리스트) 반환
- 학생 접근 권한(승인 수강 여부) 검증은 기존 규칙 유지
- 회귀 방지를 위한 StudentService 테스트 추가

### Frontend
- 학생 강좌 리스트에서 강의 0건 과목도 카드로 노출
- 강좌 상세 페이지에서 강의 없음(empty state) UX 명확화
- 영상/포스팅 미존재 상태에서 오류 페이지 대신 정상 안내 노출

## 입력값 / 출력값

### 입력값
- 학생 계정(해당 과목 enrollment 상태: `APPROVED`)
- 강의 업로드 없는 과목 데이터

### 출력값
- 학생 강좌 목록에 해당 과목 노출
- 과목 상세 진입 성공, `posts: []` 상태에서도 페이지 정상 렌더링

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/student/StudentService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/enrollment/EnrollmentRepository.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/CourseRepository.java` (필요 시)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/student/StudentServiceTest.java` (신규)

### Frontend
- `FrontEnd/client/src/services/studentService.ts`
- `FrontEnd/client/src/pages/StudentCourseListPage.tsx`
- `FrontEnd/client/src/pages/StudentCourseDetailPage.tsx`
- `FrontEnd/client/src/types/student.ts` (필요 시)

## 비수정 대상 파일
- 관리자 인증/승인 기능
- 강사 수강 승인 화면
- Q&A 도메인 로직

## 구현 단계
1. 백엔드에서 승인된 수강 과목을 `AuditJob` 유무와 분리해 조회하도록 로직을 변경한다.
2. 과목 상세/포스팅 API가 강의가 없어도 과목 정보 기반으로 응답하도록 보완한다.
3. 학생 접근 권한 검증(`APPROVED`)은 기존과 동일하게 유지한다.
4. 프론트 강좌 리스트/상세 UI에서 빈 강의 상태를 정상 화면으로 처리한다.
5. 백엔드 단위 테스트와 프론트 빌드로 회귀를 검증한다.

## 완료 조건
- 승인된 학생은 강의가 0건인 과목도 학생 강좌 리스트에서 확인 가능
- 해당 과목 상세 페이지 진입 시 오류 없이 빈 상태 안내 표시
- 기존 승인되지 않은 과목 접근 차단 로직은 그대로 유지

## 테스트 항목
1. 승인된 과목(강의 0건)이 `/api/student/courses` 응답에 포함되는지 확인
2. 동일 과목의 `/api/student/courses/{courseId}/posts` 응답이 200 + `posts: []`인지 확인
3. 미승인 과목 접근 시 `COURSE_ACCESS_DENIED` 유지 확인
4. 학생 강좌 상세 화면에서 빈 강의 안내 UI 노출 확인
5. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.student.StudentServiceTest"`
6. `cd FrontEnd/client && npm run -s build`

## 의존성 / 주의사항
- 기존 API 응답 포맷(`ApiResponse.ok`)과 필드명은 유지한다.
- 강의 0건 과목 처리 시 기존 강의/영상 재생 API 권한 체크가 약화되지 않도록 주의한다.
- 페이지 진입 가능과 영상 재생 가능은 분리해서 검증한다.

## 진행 상태
- 2026-04-12: 구현 완료
- 완료 리포트: `docs/tasks/2026-04-12_empty_course_student_access_feature_complete.md`
