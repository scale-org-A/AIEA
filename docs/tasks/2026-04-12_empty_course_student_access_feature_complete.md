# 2026-04-12 빈 강의 과목 학생 접근 기능 구현 완료

## 작업 요약
- 작업명: 강의 업로드가 없는 과목도 학생 페이지에서 진입 가능하도록 개선
- 날짜: 2026-04-12
- 상태: 완료

## 구현 내용

### Backend
1. 승인 과목 목록 조회를 `Enrollment(APPROVED)` 기준으로 변경
- 강의(`AuditJob`)가 0건이어도 과목 카드가 응답에 포함되도록 보완

2. 학생 과목 상세/포스팅 조회 로직 보완
- 강의가 없는 과목에서 `COURSE_NOT_FOUND`로 실패하지 않고 빈 리스트 응답
- 접근제어(`APPROVED` 수강 여부)는 기존 그대로 유지

3. 쿼리 최적화 보완
- `EnrollmentRepository`에 `@EntityGraph` 기반 조회 메서드 추가

4. 단위 테스트 추가
- `StudentServiceTest` 신규 추가
- 빈 강의 과목 노출/상세 진입/권한 차단 시나리오 검증 케이스 작성

5. 빌드 차단 이슈 정리
- `StudentQnaController`의 `@RequestBody` 사용에 필요한 import 정합성 확인
- 백엔드 컴파일 재검증 통과

### Frontend
1. 학생 강좌 리스트 CTA 문구 개선
- `포스팅 보기` → `강좌 입장`

2. 학생 강좌 상세 빈 상태 UX 보완
- 강의가 0건일 때 안내 문구를 명확히 노출
- 포스팅 데모 영역은 강의가 있을 때만 렌더링

3. 타입 호환 export 보강
- `instructorService`에 `updateInstructorQnaResolved` 호환 export 추가
- 기존 호출부와 신규 함수명 간 불일치로 인한 빌드 실패 해소

## 주요 변경 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/student/StudentService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/enrollment/EnrollmentRepository.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/student/StudentServiceTest.java` (신규)

### Frontend
- `FrontEnd/client/src/pages/StudentCourseListPage.tsx`
- `FrontEnd/client/src/pages/StudentCourseDetailPage.tsx`

## 테스트 / 검증

### Backend
- 실행 명령:
  - `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew compileJava`
  - `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.student.StudentServiceTest"`
- 결과:
  - `compileJava` 성공
  - `StudentServiceTest` 성공 (`BUILD SUCCESSFUL`)

### Frontend
- 실행 명령:
  - `cd FrontEnd/client && npm run -s build`
- 결과:
  - 빌드 성공 (`vite build` 완료)

## 남은 확인 사항
- [ ] 통합 시나리오(학생 승인 후 빈 강의 과목 진입) 수동 QA 수행
