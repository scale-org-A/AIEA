# 목적
`project_list.md`의 7.2 플로우 중 누락된 "과목 개설(과목명 + 강의계획서 업로드 + 과목코드 생성)" 백엔드 경로를 구현한다.

# 범위
- INSTRUCTOR 전용 과목 생성/조회 API 추가
- 과목코드(영문+숫자 8자리) 생성 및 중복 방지
- 강의계획서 업로드 수용 및 학습목표 파싱 결과 저장(베스트에포트)
- 녹화 포스팅 생성 시 과목 소유권 검증(본인 과목만 허용)

# 입력값 / 출력값
## 입력값
- `POST /api/instructor/courses` multipart
  - `name` (required)
  - `syllabusFile` (required)
  - `syllabusText` (optional, 파싱 보조)
- 인증 사용자(UserDetails)

## 출력값
- 과목 생성 응답: `courseId`, `courseCode`, `name`, `learningObjectives`, `createdAt`
- 과목 목록 응답: 생성일 역순 리스트

# 수정 대상 파일
- `BackEnd/BE/src/main/java/com/eduaudit/be/domain/course/**` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseController.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/dto/**` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/ErrorCode.java` (필요 시)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/**` (신규)

# 비수정 대상 파일
- 관리자 인증 로그 관련 도메인
- 학생 Q&A 도메인
- 외부 라이브러리/빌드 설정 변경

# 구현 단계
1. `Course` 엔티티/리포지토리 추가 (`courseCode`, `name`, `instructor`, `syllabus*`, `learningObjectives`).
2. 과목 생성 서비스 구현:
   - 입력 검증
   - 8자리 코드 생성 + 중복 회피
   - syllabus에서 학습목표 파싱(베스트에포트)
   - DB 저장
3. `GET /api/instructor/courses`, `POST /api/instructor/courses` 컨트롤러 추가.
4. `InstructorPostService.createPost`에서 `courseId`가 본인 소유 과목인지 검증.
5. 단위 테스트(코드 생성 규칙/소유권 검증 핵심) 추가.

# 완료 조건
- 강사가 과목을 생성하고 즉시 목록에서 조회 가능
- 과목코드는 8자리 영문+숫자
- 타인 과목 ID로 포스팅 생성 시 거부
- 기존 인증/포스팅 API 계약 파괴 없음

# 테스트 항목
1. 과목 생성 정상(201 또는 200) + 코드 길이/패턴 확인
2. 과목 목록 조회 정상
3. 타인 과목으로 포스팅 시 권한 에러
4. 백엔드 관련 테스트 통과

# 의존성 / 주의사항
- `project_list.md` 요구를 따르되 현재 코드 구조를 존중해 최소 침습으로 구현한다.
- 라이브러리 추가 금지, 파서는 베스트에포트로 구현한다.
