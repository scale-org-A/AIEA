# AIEA 페이지/기능 및 API 규약 (Draft v0.1)

## 1. 의제
- 필요한 페이지와 기능 정의
- 기능 구현을 위한 API 규약 정의

---

## 2. 페이지 정의

## 2.1 인증
### `AuthPage` (로그인/회원가입)
- 로그인
  - 이메일/비밀번호 입력
  - 로그인 성공 시 역할별 대시보드 이동
- 회원가입
  - 이름/이메일/비밀번호/역할(STUDENT, INSTRUCTOR)
  - 이메일 중복 확인

## 2.2 학생
### `StudentCourseListPage` (강좌 리스트)
- 수강 중 강좌 목록 조회
- 강좌별 진도율/강사명/썸네일 표시

### `StudentCourseDetailPage` (강좌 상세 + 강좌 동영상)
- 강좌 내 강의 목록 조회
- 강의 선택 시 동영상 재생 URL 조회 후 플레이어 재생

## 2.3 강사
### `InstructorRecordingPage` (녹화/포스팅)
- 녹화 상태 전환: `녹화 시작 -> 녹화중 -> 녹화끝` (프론트 로컬 상태)
- 녹화 종료 후 포스팅 폼 표시
  - 제목
  - 내용
  - 부교재 첨부(다중 파일)
  - 녹화 파일은 자동 첨부(사용자 수동 첨부 없음)
- 포스팅 API 전송 후 업로드 작업 상태 확인

### `InstructorRecentUploadsPage` (최근 업로드 작업)
- 최근 업로드된 작업 목록 조회
- 상태(업로드 완료/분석중/완료/실패), 생성시각 표시

### `InstructorDashboardPage` (대시보드)
- 강의-교육과정 괴리율 그래프
  - LLM이 강의계획서를 기준으로 강의별 `0~100` 점수 생성
  - 점수/괴리율 시계열 그래프 표시

---

## 3. 공통 API 규약
- Base URL: `/api`
- 인증: `Authorization: Bearer <accessToken>`
- Content-Type: `application/json` (`multipart/form-data` 업로드 시)

### 3.1 공통 응답 포맷
성공:
```json
{
  "success": true,
  "data": {}
}
```

실패:
```json
{
  "success": false,
  "error": {
    "code": "ERROR_CODE",
    "message": "오류 메시지"
  }
}
```

### 3.2 권한(Role)
- `STUDENT`
- `INSTRUCTOR`

---

## 4. API 상세

## 4.1 인증 API

### 회원가입
`POST /api/auth/register`

Request:
```json
{
  "name": "홍길동",
  "email": "user@example.com",
  "password": "Secure123!",
  "role": "STUDENT"
}
```

Response `201`:
```json
{
  "success": true,
  "data": {
    "user": {
      "id": 1,
      "name": "홍길동",
      "email": "user@example.com",
      "role": "STUDENT"
    },
    "accessToken": "eyJ...",
    "refreshToken": "eyJ..."
  }
}
```

### 로그인
`POST /api/auth/login`

Request:
```json
{
  "email": "user@example.com",
  "password": "Secure123!"
}
```

Response `200`: 회원가입 응답과 동일 구조

### 토큰 재발급
`POST /api/auth/refresh`

### 이메일 중복 확인
`GET /api/auth/check-email?email=user@example.com`

Response `200`:
```json
{
  "success": true,
  "data": {
    "exists": false
  }
}
```

---

## 4.2 학생 API

### 강좌 리스트 조회
`GET /api/student/courses?page=0&size=20`

Response `200`:
```json
{
  "success": true,
  "data": {
    "courses": [
      {
        "courseId": 101,
        "title": "자료구조 기초",
        "instructorName": "김강사",
        "thumbnailUrl": "https://cdn.example.com/course-101.png",
        "progress": 45
      }
    ],
    "pagination": {
      "page": 0,
      "size": 20,
      "total": 1,
      "totalPages": 1
    }
  }
}
```

### 강좌 상세(강의 목록) 조회
`GET /api/student/courses/{courseId}`

Response `200`:
```json
{
  "success": true,
  "data": {
    "courseId": 101,
    "title": "자료구조 기초",
    "lectures": [
      {
        "lectureId": 1001,
        "title": "배열과 연결리스트",
        "durationSec": 1800
      }
    ]
  }
}
```

### 강의 동영상 재생정보 조회
`GET /api/student/lectures/{lectureId}/video`

Response `200`:
```json
{
  "success": true,
  "data": {
    "lectureId": 1001,
    "playbackUrl": "https://cdn.example.com/hls/1001.m3u8?token=...",
    "expiresAt": "2026-04-09T12:00:00Z"
  }
}
```

---

## 4.3 강사 API

### 과목 개설
`POST /api/instructor/courses`

설명:
- 과목 생성은 `과목명 + 강의계획서 PDF`를 기준으로 처리한다.
- 서버는 강의계획서 텍스트를 베스트에포트로 추출하고, `learningObjectives`를 구조화해 저장한다.
- 주차별 TXT 생성 없이도 과목 생성이 성공해야 한다.

Request (`multipart/form-data`):
- `name` (required)
- `syllabusFile` (required, PDF)
- `syllabusText` (optional, 보조 텍스트)

Response `201`:
```json
{
  "success": true,
  "data": {
    "courseId": 101,
    "courseCode": "AB12CD34",
    "name": "자료구조 기초",
    "learningObjectives": [
      "자료구조의 필요성과 분류를 설명할 수 있다.",
      "배열과 연결리스트의 차이를 설명할 수 있다."
    ],
    "createdAt": "2026-04-13T10:00:00"
  }
}
```

### 녹화 종료 후 포스팅 생성
`POST /api/instructor/posts`

설명:
- 녹화 시작/중/끝 자체는 프론트 로컬 상태
- 녹화 끝난 뒤 이 API로 포스팅 생성
- 녹화 파일은 프론트가 자동 첨부하여 서버로 전송
- 괴리율 계산은 저장된 과목의 `learningObjectives` 또는 `syllabusText`를 기준으로 수행한다.

Request (`multipart/form-data`):
- `title` (required)
- `content` (required)
- `courseId` (required)
- `recordingFile` (required, 자동 첨부)
- `supplementaryFiles` (optional, 다중)

Response `202`:
```json
{
  "success": true,
  "data": {
    "postId": 5001,
    "analysisJobId": "aj_12345",
    "status": "ANALYZING",
    "statusUrl": "/api/instructor/posts/5001/status"
  }
}
```

### 포스팅 분석 상태 조회
`GET /api/instructor/posts/{postId}/status`

상태값:
- `UPLOADED`
- `TRANSCRIBING`
- `ANALYZING`
- `COMPLETED`
- `FAILED`

Response `200`:
```json
{
  "success": true,
  "data": {
    "postId": 5001,
    "status": "COMPLETED",
    "alignmentScore": 83,
    "gapRate": 17,
    "completedAt": "2026-04-09T10:10:00Z"
  }
}
```

### 포스팅 상세 조회
`GET /api/instructor/posts/{postId}`

Response `200`:
```json
{
  "success": true,
  "data": {
    "postId": 5001,
    "title": "자료구조 3주차",
    "content": "연결리스트와 스택을 설명합니다.",
    "courseId": 101,
    "status": "COMPLETED",
    "createdAt": "2026-04-09T09:50:00Z",
    "updatedAt": "2026-04-09T10:15:00Z"
  }
}
```

### 포스팅 메타 수정
`PATCH /api/instructor/posts/{postId}`

Request (`application/json`):
- `title` (optional, non-blank)
- `content` (optional, non-blank)
- `courseId` (optional, 1 이상 정수)

Response `200`:
```json
{
  "success": true,
  "data": {
    "postId": 5001,
    "title": "자료구조 3주차 (수정)",
    "content": "연결리스트/스택/큐 핵심 비교",
    "courseId": 101,
    "updatedAt": "2026-04-12T15:00:00Z"
  }
}
```

### 최근 업로드 작업 조회
`GET /api/instructor/posts/recent?limit=10`

Response `200`:
```json
{
  "success": true,
  "data": {
    "items": [
      {
        "postId": 5001,
        "title": "자료구조 3주차",
        "status": "COMPLETED",
        "createdAt": "2026-04-09T09:50:00Z",
        "alignmentScore": 83
      }
    ]
  }
}
```

### 강사 과목 수정
`PATCH /api/instructor/courses/{courseId}`

Request (`application/json`):
- `name` (required, non-blank)
- `syllabusText` (optional)

Response `200`:
```json
{
  "success": true,
  "data": {
    "courseId": 101,
    "name": "자료구조 심화",
    "syllabusText": "학습목표 업데이트",
    "updatedAt": "2026-04-12T15:10:00Z"
  }
}
```

### 강사 과목 삭제
`DELETE /api/instructor/courses/{courseId}`

규칙:
- 과목에 연결된 포스팅(`audit_jobs`) 또는 수강신청(`enrollments`)이 존재하면 삭제를 차단한다.
- 삭제 차단 시 `VALIDATION_ERROR`를 반환한다.

Response `200`:
```json
{
  "success": true,
  "data": null
}
```

---

## 4.4 강사 대시보드 API

### 괴리율 그래프 데이터 조회
`GET /api/instructor/dashboard/deviation?from=2026-04-01&to=2026-04-30&courseId=101`

규칙:
- `alignmentScore`: LLM이 강의계획서 대비로 산정한 `0~100` 점수
- `gapRate = 100 - alignmentScore`

Response `200`:
```json
{
  "success": true,
  "data": {
    "summary": {
      "lectureCount": 12,
      "avgAlignmentScore": 78,
      "avgGapRate": 22
    },
    "series": [
      {
        "postId": 5001,
        "lectureTitle": "자료구조 3주차",
        "recordedAt": "2026-04-09T09:50:00Z",
        "alignmentScore": 83,
        "gapRate": 17
      }
    ]
  }
}
```

---

## 5. 권한 매트릭스
| Endpoint | STUDENT | INSTRUCTOR |
|---|---:|---:|
| `POST /api/auth/register` | O | O |
| `POST /api/auth/login` | O | O |
| `POST /api/auth/refresh` | O | O |
| `GET /api/auth/check-email` | O | O |
| `GET /api/student/courses` | O | X |
| `GET /api/student/courses/{courseId}` | O | X |
| `GET /api/student/lectures/{lectureId}/video` | O | X |
| `POST /api/instructor/posts` | X | O |
| `GET /api/instructor/posts/{postId}/status` | X | O(본인) |
| `GET /api/instructor/posts/{postId}` | X | O(본인) |
| `PATCH /api/instructor/posts/{postId}` | X | O(본인) |
| `GET /api/instructor/posts/recent` | X | O(본인) |
| `PATCH /api/instructor/courses/{courseId}` | X | O(본인 과목) |
| `DELETE /api/instructor/courses/{courseId}` | X | O(본인 과목) |
| `GET /api/instructor/dashboard/deviation` | X | O(본인) |

---

## 6. 처리 흐름(강사)
1. 프론트에서 녹화 시작/중/끝 상태를 로컬로 관리
2. 녹화가 끝나면 포스팅 폼에 제목/내용/부교재 입력
3. 프론트가 녹화파일(`recordingFile`)을 자동 포함하여 `POST /api/instructor/posts` 호출
4. 서버는 STT + LLM 분석으로 `alignmentScore(0~100)` 생성
5. 프론트는 상태 API를 폴링하고 완료 시 대시보드 그래프에 반영
