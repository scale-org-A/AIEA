# 목적
승인된 학생이 강의가 아직 없는 과목에도 접근할 수 있도록, 학생 과목 조회/상세 API를 강의 존재 여부와 분리해 동작하도록 보완한다.

# 범위
- 학생 강좌 목록: 강의 0건 과목 포함
- 학생 강좌 상세/포스팅: 강의 0건 시 빈 리스트 응답
- 접근제어: 승인(`APPROVED`) 수강생만 과목 접근 허용

# 입력값 / 출력값
- 입력값: studentUserId, courseId
- 출력값: 강의가 없는 과목도 `courses[]` / `posts[]` 응답으로 정상 반환

# 수정 대상 파일
- BackEnd/BE/src/main/java/com/eduaudit/be/api/student/StudentService.java
- BackEnd/BE/src/main/java/com/eduaudit/be/domain/enrollment/EnrollmentRepository.java
- BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/CourseRepository.java (필요 시)
- BackEnd/BE/src/test/java/com/eduaudit/be/api/student/StudentServiceTest.java (신규)

# 비수정 대상 파일
- 수강신청 생성/승인 API 로직
- 관리자/강사 인증 로직
- Q&A 서비스

# 구현 단계
1. 학생의 `APPROVED` enrollment 기준으로 과목 목록을 구성한다.
2. 과목별 `AuditJob`이 없을 때도 강좌 카드 생성이 가능하도록 기본값(진도율 0 등)을 적용한다.
3. `getCoursePosts`에서 강의가 없을 경우 `COURSE_NOT_FOUND` 대신 빈 `posts`를 반환한다.
4. `getCourseDetail`도 과목 실존 + 수강 승인 기준으로 동작하도록 보완한다.
5. StudentService 단위 테스트를 추가해 빈 강의 과목 접근 시나리오를 검증한다.

# 완료 조건
- 승인된 학생은 강의 0건 과목을 목록/상세에서 조회 가능
- 미승인 학생 접근은 기존처럼 차단
- 기존 강의 존재 과목 응답 구조와 호환성 유지

# 테스트 항목
- 강의 0건 승인 과목 목록 노출 검증
- 강의 0건 과목 posts 빈 리스트 응답 검증
- 미승인 접근 차단(`COURSE_ACCESS_DENIED`) 검증
- `./gradlew test --tests "com.eduaudit.be.api.student.StudentServiceTest"` 통과

# 의존성 / 주의사항
- `EnrollmentStatus.APPROVED` 기준을 느슨하게 변경하지 않는다.
- 과목명/강사명은 `Course` 엔티티 기준으로 채워 UI가 깨지지 않게 한다.
- N+1 쿼리 이슈가 발생하지 않도록 리포지토리 조회 방식을 점검한다.
