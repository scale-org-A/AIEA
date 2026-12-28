# 목적
학생 수강신청 승인 플로우와 Q&A 확장 플로우(질문 대상/공개 여부/미해결 처리)를 백엔드에서 E2E로 구현한다.

# 범위
- 수강신청: 신청/조회/승인/거절 API 및 권한
- 접근제어: 승인된 학생만 과목/포스팅/영상 접근
- Q&A: course/lecture 연결, 질문대상(AI/강사), 공개여부, resolved 상태, 강사 미해결 목록
- AI 대상 질문 즉시 답변 생성(내부 서비스)

# 입력값 / 출력값
- 입력값: courseCode, enrollment action(APPROVE/REJECT), qna metadata(courseId, lectureId, targetType, visibility)
- 출력값: 신청/승인 상태, Q&A 생성/수정/조회 응답(확장 필드 포함)

# 수정 대상 파일
- BackEnd/BE/src/main/java/com/eduaudit/be/domain/**
- BackEnd/BE/src/main/java/com/eduaudit/be/api/student/**
- BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/**
- BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/**

# 비수정 대상 파일
- 인증/관리자 승인 기존 플로우 파일
- 빌드 설정/라이브러리 의존성

# 구현 단계
1. Enrollment 도메인/리포지토리 추가
2. 학생 신청/조회 API 추가
3. 강사 대기목록/승인·거절 API 추가
4. StudentService 접근권한에 승인 체크 적용
5. Q&A 엔티티/DTO/서비스/컨트롤러 확장
6. AI 질문 즉시응답 서비스 연결

# 완료 조건
- 학생 신청 → 강사 승인/거절 → 학생 조회까지 API 동작
- 승인되지 않은 학생의 강좌 접근 차단
- Q&A 확장 필드가 저장/조회/필터링에 반영

# 테스트 항목
- 학생 신청 생성/중복 신청 검증
- 강사 승인·거절 상태 전이 검증
- 미승인 강좌 접근 차단 검증
- AI 질문 즉시 답변 생성 검증
- 강사용 미해결 목록/답변/resolved 토글 검증

# 의존성 / 주의사항
- docs/project_list.md 플로우 준수
- 기존 API 응답 포맷(ApiResponse.ok) 유지
- 최소 수정 원칙 준수

## 2026-04-12 장애 대응 메모 (Q&A 오류 페이지 이슈)
- 증상: 학생이 `/student/qna` 진입 시 오류 페이지로 즉시 이동
- 원인: Q&A 확장 필드(`target_type`, `visibility`, `resolved`)를 사용하는 코드가 배포된 상태에서, 기존 `student_qna` 테이블에 해당 컬럼이 없어 조회 시 서버 예외 발생
- 근거:
  - 엔티티는 확장 필드를 `NOT NULL` 전제로 사용: `BackEnd/BE/src/main/java/com/eduaudit/be/domain/qna/StudentQna.java`
  - 프론트는 Q&A 초기 API 실패 시 `/error`로 리다이렉트: `FrontEnd/client/src/pages/StudentQnaPage.tsx`
- 조치:
  - 수동 마이그레이션 SQL 추가:
    - `BackEnd/BE/src/main/resources/db/manual/2026-04-12-student-qna-target-visibility-resolved-columns.sql`
  - 적용 내용:
    - 컬럼 추가: `target_type`, `visibility`, `resolved`
    - 기존 행 백필: `INSTRUCTOR`, `PUBLIC`, `FALSE`
    - `NOT NULL` + `DEFAULT` 설정
- 검증:
  - `information_schema.columns` 조회 결과 3개 컬럼 모두 `is_nullable=NO`
  - 기존 데이터 `NULL` 카운트 `0|0|0` 확인
