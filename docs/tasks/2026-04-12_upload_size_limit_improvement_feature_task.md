# 업로드 파일 크기 제한 개선 기능 구현

## 목적
현재 업로드 파일이 10MB를 초과하면 요청이 실패하고 사용자에게 충분한 안내가 제공되지 않는다.  
강좌 포스팅(녹화 파일) 기준 허용 용량을 **1.5GB(1536MB)** 로 확장하고, 초과 시 프론트/백엔드 모두에서 명확한 피드백을 제공하도록 개선한다.

## 범위

### Backend
- 전역 multipart 제한(`spring.servlet.multipart.*`)을 1.5GB 업로드를 수용 가능한 수준으로 조정
- 하드코딩된 10MB 크기 검증 로직을 사용처별 정책으로 분리
  - 녹화 파일: **1.5GB**
  - 강의계획서/Q&A 첨부: 기존 정책(10MB) 유지
- 파일 크기 초과 예외를 일관된 에러 코드/메시지로 반환(`FILE_TOO_LARGE`, HTTP 413)
- 주요 업로드 경로 회귀 방지 테스트 추가

### Frontend
- 파일 선택 시점 사전 크기 검증(요청 전 차단) 및 즉시 안내 메시지 표시
  - 녹화 파일: 1.5GB 기준
  - 기타 첨부 파일: 기존 정책 기준
- 업로드 폼에 허용 파일 크기 문구 노출
- 서버에서 `FILE_TOO_LARGE` 응답 수신 시 사용자 친화 문구로 매핑

## 입력값 / 출력값

### 입력값
- 강사 포스팅 업로드 파일(녹화 파일/추가 자료)
- 강의계획서 파일
- 학생 Q&A 첨부 파일
- 업로드 크기 정책 설정값(환경설정)

### 출력값
- 허용 범위 내 파일: 정상 업로드
- 허용 범위 초과 파일: 요청 전 프론트 즉시 차단 또는 백엔드 413 + 명확한 에러 메시지
- 사용자 화면에서 “왜 실패했는지/얼마까지 가능한지”를 확인 가능

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/resources/application.properties`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/util/FileValidator.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/GlobalExceptionHandler.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/student/StudentQnaService.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/instructor/**` (필요 시)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/student/**` (필요 시)

### Frontend
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- `FrontEnd/client/src/pages/DashboardPage.tsx` (강의계획서 업로드 폼)
- `FrontEnd/client/src/pages/StudentQnaCreateWindowPage.tsx` (첨부파일)
- `FrontEnd/client/src/pages/StudentQnaPage.tsx` (첨부파일 수정 포함 시)
- `FrontEnd/client/src/services/httpError.ts` (오류 메시지 매핑 필요 시)

## 비수정 대상 파일
- 인증/인가 정책 로직
- 관리자 인증 로그 기능
- 업로드 외 도메인 비즈니스 로직

## 구현 단계
1. 업로드 정책을 사용처별로 확정한다(녹화 1.5GB, 계획서/Q&A 첨부 10MB).
2. 백엔드 multipart 전역 제한을 1.5GB 수용 가능하도록 조정한다.
3. `FileValidator` 및 각 서비스 검증 로직에서 정책값 기반으로 파일 크기를 검사한다.
4. 파일 초과 예외 메시지를 “허용 크기 + 현재 파일 크기” 형태로 표준화한다.
5. 프론트 업로드 폼에서 파일 선택 즉시 크기 검증을 수행하고 제출 버튼 전에 차단한다.
6. 프론트 화면에 파일 크기 제한 안내 문구를 노출한다.
7. 서버 `FILE_TOO_LARGE` 응답을 일관된 사용자 메시지로 보여준다.
8. 빌드/테스트로 회귀를 검증한다.

## 완료 조건
- 강좌 포스팅에서 **1.5GB 이하** 파일 업로드 가능
- 초과 파일은 요청 전에 프론트에서 차단되거나, 서버에서 413으로 명확히 안내
- 강의계획서/Q&A 첨부의 기존 정책은 의도한 범위 내에서 유지
- 업로드 실패 시 오류 페이지가 아닌 폼 내 피드백으로 원인 확인 가능

## 테스트 항목
1. 녹화 파일 1.5GB 이하 업로드 성공(강좌 포스팅)
2. 녹화 파일 1.5GB 초과 선택 시 프론트 즉시 에러 표출 및 제출 차단
3. 서버 측 초과 케이스에서 `FILE_TOO_LARGE` + 413 응답 확인
4. 강의계획서/Q&A 첨부 업로드 정책 회귀 확인
5. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "*Instructor*ServiceTest" --tests "*StudentQna*Test"`
6. `cd FrontEnd/client && npm run -s build`

## 의존성 / 주의사항
- 업로드 상한을 1.5GB로 늘리면 서버 메모리/스토리지 사용량과 업로드 시간(네트워크 지연)이 크게 증가할 수 있어 운영 한도와 인프라 용량을 반드시 확인해야 한다.
- 전역 multipart 한도와 서비스 레벨 한도를 함께 관리해야, 경로별 정책이 일관되게 유지된다.
- 프론트 제한값과 백엔드 제한값이 불일치하면 다시 UX 혼선이 발생하므로 단일 정책 소스(환경변수/런타임 config)로 동기화가 필요하다.

## 진행 상태
- 2026-04-12: task 초안 작성
- 2026-04-12: backend/frontend 병렬 구현 완료

## 결과
- 업로드 정책을 사용처별로 분리 적용했다.
- 강좌 녹화 파일은 1.5GB(1536MB)까지 허용되도록 반영했다.
- 강의계획서와 Q&A 첨부파일은 기존 10MB 제한을 유지했다.
- 프론트에서 파일 선택 즉시 크기 초과를 차단하고, 폼 내 안내 메시지를 노출하도록 반영했다.
- 서버에서 크기 초과 시 `FILE_TOO_LARGE`(413) 응답 메시지를 제한값 기준으로 명확화했다.

적용 파일:
- Backend
  - `BackEnd/BE/src/main/resources/application.properties`
  - `BackEnd/BE/src/main/java/com/eduaudit/be/common/util/FileValidator.java`
  - `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/GlobalExceptionHandler.java`
  - `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorPostService.java`
  - `BackEnd/BE/src/main/java/com/eduaudit/be/api/instructor/InstructorCourseService.java`
  - `BackEnd/BE/src/main/java/com/eduaudit/be/api/student/StudentQnaService.java`
- Frontend
  - `FrontEnd/client/src/services/httpError.ts`
  - `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
  - `FrontEnd/client/src/pages/DashboardPage.tsx`
  - `FrontEnd/client/src/pages/StudentQnaCreateWindowPage.tsx`
  - `FrontEnd/client/src/pages/StudentQnaPage.tsx`

검증 결과:
- `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.instructor.InstructorPostServiceTest" --tests "com.eduaudit.be.api.instructor.InstructorCourseServiceTest" --tests "com.eduaudit.be.api.student.StudentQnaServiceTest"` 통과
- `cd FrontEnd/client && npm run -s build` 통과

## 개선점
- 제한값(1.5GB/10MB)이 백엔드/프론트에 분산되어 있어, 추후 `runtime config API` 또는 환경변수 기반 단일 소스로 통합하면 운영 변경 비용을 줄일 수 있다.
- 1.5GB 대용량 업로드는 네트워크 품질 영향이 커서, 다음 단계로 청크 업로드(재시도/중단 복구)를 도입하면 실패율을 낮출 수 있다.
- 업로드 진행률/예상 시간/실패 원인(용량 초과, 네트워크, 포맷 불일치) 분리 표시는 사용자 혼선을 줄이는 데 효과적이다.
