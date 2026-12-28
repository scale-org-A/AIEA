# 버그 리포트
- 증상: 현재 자동화 테스트/빌드 기준 치명적 오류는 재현되지 않음
- 재현 방법:
  1. Backend: `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.student.StudentEnrollmentServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorQnaServiceTest"`
  2. Frontend: `cd FrontEnd/client && npm run -s build`
- 예상 원인: 없음
- 실제 원인: 없음
- 수정 대상: 없음
- 수정 제안:
  - 통합 시나리오(E2E)에서 학생 신청→강사 승인→학생 강좌 접근을 API 단계로 추가 검증 권장
  - Q&A 비공개 정책은 공개 목록 API가 추가될 때 추가 검증 필요
- 우선순위: MEDIUM
