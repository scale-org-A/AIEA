# AIEA — AI Education Auditor 프로젝트 계획서

> AI 기반 교육과정 감사 엔진 (AI Education Auditor)
> 강의 녹화 → STT 변환 → 강의계획서 대비 괴리율 자동 산출 풀스택 웹 애플리케이션

---

## 목차

1. [프로젝트 개요](#1-프로젝트-개요)
2. [기술 스택](#2-기술-스택)
3. [권한 체계](#3-권한-체계)
4. [회원 정보 정의](#4-회원-정보-정의)
5. [기능 명세](#5-기능-명세)
   - 5.1 [공통 기능 (인증)](#51-공통-기능-인증)
   - 5.2 [학생 (STUDENT) 기능](#52-학생-student-기능)
   - 5.3 [선생님 (TEACHER) 기능](#53-선생님-teacher-기능)
   - 5.4 [관리자 (ADMIN) 기능](#54-관리자-admin-기능)
6. [추가 기능 (보완 사항)](#6-추가-기능-보완-사항)
7. [전체 워크플로우](#7-전체-워크플로우)
   - 7.1 [회원가입 · 인증 플로우](#71-회원가입--인증-플로우)
   - 7.2 [과목 개설 · 강의 녹화 · STT · 괴리율 분석 플로우](#72-과목-개설--강의-녹화--stt--괴리율-분석-플로우)
   - 7.3 [수강신청 플로우](#73-수강신청-플로우)
   - 7.4 [Q&A 플로우](#74-qa-플로우)
8. [API 명세서](#8-api-명세서)
   - 8.1 [인증 API](#81-인증-api)
   - 8.2 [학생 API](#82-학생-api)
   - 8.3 [선생님 API](#83-선생님-api)
   - 8.4 [관리자 API](#84-관리자-api)
   - 8.5 [과목 · 수강 공통 API](#85-과목--수강-공통-api)
   - 8.6 [Q&A API](#86-qa-api)
   - 8.7 [감사 · STT API](#87-감사--stt-api)
   - 8.8 [알림 API](#88-알림-api)
9. [데이터베이스 스키마](#9-데이터베이스-스키마)
10. [프로젝트 구조](#10-프로젝트-구조)

---

## 1. 프로젝트 개요

AIEA(AI Education Auditor)는 선생님의 실제 강의 내용과 사전에 제출된 강의계획서를 자동으로 비교하여 **괴리율(일치율)**을 산출하는 교육과정 감사 엔진이다.

### 핵심 기능 요약

| 기능 | 설명 |
|------|------|
| 강의 녹화 | 선생님 화면 + 음성 동시 녹화 (브라우저 기반) |
| STT 변환 | Google Cloud Speech-to-Text를 통한 음성 → 텍스트 변환 (청크 분할 처리) |
| 괴리율 분석 | Gemini API로 스크립트 vs 과목 학습목표/강의계획서 텍스트 비교 및 점수 산출 |
| Q&A 게시판 | AI 또는 강사에게 질문, 과목·영상 단위 연결 |
| 수강 관리 | 과목코드 기반 수강신청 + 선생님 승인 체계 |

---

## 2. 기술 스택

| 분류 | 기술 |
|------|------|
| Frontend | React + TypeScript + Tailwind CSS |
| Backend | Spring Boot 4.0.5, Java 25 |
| Build Tool | Gradle (Kotlin DSL) |
| Database | MySQL 8.x |
| ORM | Spring Data JPA + Flyway (마이그레이션) |
| 인증 | JWT (Access Token + Refresh Token) |
| STT | Google Cloud Speech-to-Text (청크 분할 전송) |
| LLM 분석 | Gemini API (gemini-2.5-flash) |
| 파일 저장 | S3-compatible (로컬: MinIO, 프로덕션: AWS S3) |
| 비동기 처리 | Spring Async + Spring Batch |
| 캐싱 | Redis (Spring Cache) |
| 실시간 통신 | SSE (Server-Sent Events) — STT·분석 진행률 |
| 이메일 | Spring Mail (비밀번호 재설정, 알림) |
| 컨테이너 | Docker + docker-compose |

---

## 3. 권한 체계

```
STUDENT  — 학생
TEACHER  — 선생님 (관리자 승인 필요)
ADMIN    — 관리자 (DB 직접 삽입으로만 생성)
```

### 권한별 페이지 접근

| 페이지 | STUDENT | TEACHER | ADMIN |
|--------|---------|---------|-------|
| 수강 과목 목록 | O | - | - |
| 강의 영상 시청 | O (승인된 과목만) | - | - |
| 수강신청 | O | - | - |
| Q&A 게시판 | O (작성·조회) | O (답변·조회) | O |
| 녹화 · 강의 관리 | - | O | - |
| 과목 개설 | - | O | - |
| 수강신청 승인/거절 | - | O | - |
| 괴리율 대시보드 | - | O | O |
| 선생님 승인 관리 | - | - | O |
| 전체 회원 관리 | - | - | O |
| 전체 과목 접근 | - | - | O |

---

## 4. 회원 정보 정의

### STUDENT

| 필드 | 타입 | 설명 |
|------|------|------|
| name | VARCHAR(50) | 이름 |
| school | VARCHAR(100) | 학교명 |
| class_info | VARCHAR(20) | 반/번호 (예: 3반 15번) |
| phone | VARCHAR(20) | 핸드폰 번호 |
| email | VARCHAR(100) | 이메일 (로그인 ID) |
| password | VARCHAR(255) | 비밀번호 (BCrypt 암호화) |

### TEACHER

| 필드 | 타입 | 설명 |
|------|------|------|
| name | VARCHAR(50) | 이름 |
| school | VARCHAR(100) | 학교명 |
| subject | VARCHAR(50) | 담당 과목 |
| assigned_class | VARCHAR(20) | 담당 반 |
| phone | VARCHAR(20) | 핸드폰 번호 |
| email | VARCHAR(100) | 이메일 (로그인 ID) |
| password | VARCHAR(255) | 비밀번호 (BCrypt 암호화) |
| status | ENUM | PENDING / APPROVED / REJECTED |

### ADMIN

- 일반 회원가입 불가, DB SQL 직접 삽입으로만 생성
- 별도 추가 정보 필드 없음 (email + password + role=ADMIN)

---

## 5. 기능 명세

### 5.1 공통 기능 (인증)

#### 회원가입

- **학생**: 폼 작성 후 즉시 가입 완료 → 로그인 가능
- **선생님**: 폼 작성 후 `PENDING` 상태 → 관리자 승인 후 로그인 가능
- **관리자**: 일반 회원가입 불가, DB 직접 삽입

#### 로그인

- 이메일 + 비밀번호로 로그인
- 성공 시 JWT Access Token + Refresh Token 발급
- 역할(role)에 따라 페이지 라우팅
  - STUDENT → `/student/dashboard`
  - TEACHER → `/teacher/dashboard`
  - ADMIN → `/admin/dashboard`

#### 비밀번호 재설정 ✅ (추가 기능)

1. 사용자가 이메일 입력 → 재설정 링크 발송 요청
2. 서버가 임시 토큰 생성 후 이메일로 링크 발송
3. 링크 클릭 → 새 비밀번호 입력 후 재설정 완료
4. 토큰 유효시간: 30분

---

### 5.2 학생 (STUDENT) 기능

#### 수강 과목 목록

- 본인이 수강 승인된 과목 목록 표시
- 각 과목 카드에서 강의 영상 목록으로 이동

#### 강의 영상 시청

- 과목별 강의 영상 리스트
- 영상 클릭 시 S3 Presigned URL로 스트리밍 재생
- 영상 업로드 시간, 제목 표시

#### 수강신청

- 과목코드 직접 입력
- 신청 후 `PENDING` 상태 → 선생님 승인 대기
- 내 수강신청 현황 (대기 / 승인 / 거절) 확인 가능

#### Q&A 게시판

- **작성 시 선택 항목**
  - 질문 대상: AI 답변 / 강사 답변
  - 수강 과목 선택 (드롭다운)
  - 관련 영상 선택 (드롭다운 — 해당 과목의 영상 목록)
  - 공개 여부: 공개 / 비공개
    - 비공개: 본인 + 해당 선생님 + 관리자만 열람 가능
- **수정**: 본인이 작성한 Q&A 수정 가능
- **삭제**: 본인이 작성한 Q&A 삭제 가능

---

### 5.3 선생님 (TEACHER) 기능

#### 과목 개설

- 과목명 입력 + 강의계획서(PDF) 업로드
- 저장 시 **과목코드 자동 생성** (영문+숫자 8자리)
- 서버가 강의계획서 텍스트를 베스트에포트로 추출하고 학습 목표를 구조화해 DB 저장

#### 과목코드 재발급 ✅ (추가 기능)

- 코드 유출 또는 갱신 필요 시 과목코드 재발급
- 기존 코드는 즉시 만료, 신규 코드 발급

#### 강의 녹화

1. 과목 선택 드롭다운
2. **녹화 시작** 버튼 → 화면 녹화 + 음성 녹음 동시 시작 (브라우저 MediaRecorder API)
3. **녹화 종료** 버튼 → MP4 파일 생성 → S3 업로드
4. 업로드 완료 즉시 해당 과목 강의 목록에 영상 등록 (학생 시청 가능)
5. 백그라운드에서 STT 변환 자동 트리거

#### 강의 영상 삭제 ✅ (추가 기능)

- 선생님이 본인 과목의 강의 영상 삭제 가능
- S3 파일 + DB 레코드 + 관련 STT 스크립트 + 분석 결과 일괄 삭제

#### STT 변환 (자동 + 수동)

- 녹화 종료 시 자동 트리거
- 수동 재트리거 가능
- STT 처리 한도 초과 가능성이 있는 대용량 파일은 **청크 분할 처리**
  1. 영상 파일을 일정 시간 단위(예: 10분)로 분할
  2. 각 청크를 병렬로 Google Cloud Speech-to-Text 전송
  3. 결과 타임스탬프 기준으로 순서 병합
  4. 완성된 전체 스크립트 DB 저장
- **SSE 스트림**으로 진행률 실시간 제공 (`/api/v1/audit/stt/{lectureId}/stream`)

#### 괴리율 분석

- STT 완료 후 자동 트리거 (또는 수동 재분석 가능)
- Gemini API 호출: 스크립트 vs 과목 학습목표/강의계획서 텍스트 비교
- 항목별 커버리지 점수(0~100), 깊이 평가(SUPERFICIAL / ADEQUATE / THOROUGH), 누락 내용 기록
- **SSE 스트림**으로 분석 진행률 실시간 제공 (`/api/v1/audit/analyze/{lectureId}/stream`)
- 분석 완료 후 선생님 대시보드에 **일치율 그래프** 표시

#### 일치율 대시보드

- 과목별 강의 목록 + 각 강의의 일치율(%) 막대/게이지 그래프
- 과목 전체 평균 일치율 집계
- 강의 클릭 시 항목별 상세 분석 결과 팝업

#### 수강신청 대기 목록

- 과목별 수강신청 대기 중인 학생 리스트
- 학생 정보 (이름, 학교, 반/번호) 확인 후 승인 / 거절 처리

#### Q&A 미해결 질문 목록

- 본인 과목에 달린 미해결(unresolved) Q&A 목록
- 과목·영상 기준 필터
- 질문 클릭 시 답변 작성 가능

---

### 5.4 관리자 (ADMIN) 기능

#### 선생님 가입 승인/거절

- 승인 대기 중인 선생님 목록 확인
- 선생님 정보 (이름, 학교, 담당 과목, 담당 반, 이메일) 확인
- 승인: TEACHER 권한 활성화 → 로그인 가능
- 거절: 가입 거절 처리

#### 선생님 목록 조회

- 전체 승인된 선생님 목록
- 선생님별 개설 과목 목록 함께 표시
- 선생님 과목 게시판 접근 가능 (학생·선생님 게시물 모두 열람)

#### 학생 목록 조회

- 전체 학생 목록 (이름, 학교, 반/번호, 이메일)

#### 회원 강제 탈퇴

- 특정 회원 강제 탈퇴 처리

---

## 6. 추가 기능 (보완 사항)

아래 5가지는 초기 기획에서 누락되었으나 서비스 운영에 필수적인 기능으로 판단하여 추가한다.

### 6.1 비밀번호 재설정

- 이메일 기반 재설정 링크 발송
- 임시 토큰 유효시간: 30분
- 관련 API: `POST /api/v1/auth/password/reset-request`, `POST /api/v1/auth/password/reset`

### 6.2 알림 (Notification) 시스템

아래 이벤트 발생 시 인앱 알림 생성 + 이메일 발송(선택적):

| 이벤트 | 수신 대상 |
|--------|----------|
| 수강신청 승인/거절 | 학생 |
| Q&A 답변 등록 (AI·강사 모두) | 질문 작성 학생 |
| STT 변환 완료 | 해당 선생님 |
| 괴리율 분석 완료 | 해당 선생님 |
| 선생님 가입 승인/거절 | 해당 선생님 |

- 관련 API: `GET /api/v1/notifications`, `PATCH /api/v1/notifications/{id}/read`, `PATCH /api/v1/notifications/read-all`

### 6.3 강의 영상 삭제

- 선생님이 잘못 업로드된 영상 삭제 가능
- S3 파일 + DB 레코드 + STT 스크립트 + 분석 결과 일괄 삭제
- 관련 API: `DELETE /api/v1/teacher/courses/{courseId}/lectures/{lectureId}`

### 6.4 과목코드 재발급

- 코드 유출 시 또는 정기 갱신 시 사용
- 기존 코드 즉시 만료, 새 코드 발급
- 기존 수강 승인된 학생은 영향 없음 (이미 enrollment 레코드 존재)
- 관련 API: `POST /api/v1/teacher/courses/{courseId}/code/reissue`

### 6.5 Q&A 해결 완료 표시

- 선생님이 질문을 `resolved` 상태로 토글
- 선생님의 미해결 질문 리스트 (`/teacher/courses/{courseId}/qna/pending`)에서 제외
- 학생은 본인 질문의 해결 여부 확인 가능
- 관련 API: `PATCH /api/v1/qna/{qnaId}/resolve`

---

## 7. 전체 워크플로우

### 7.1 회원가입 · 인증 플로우

```
[회원가입 요청]
      │
      ├─ STUDENT ──→ 즉시 가입 완료 ──→ [로그인] ──→ JWT 발급 ──→ /student/dashboard
      │
      └─ TEACHER ──→ PENDING 상태 ──→ [관리자 승인 대기]
                                              │
                              ┌───────────────┴────────────────┐
                           승인                               거절
                              │                                │
                     APPROVED 상태                    REJECTED 상태 (재가입 필요)
                              │
                         [로그인] ──→ JWT 발급 ──→ /teacher/dashboard

[비밀번호 재설정]
      │
      └─ 이메일 입력 ──→ 재설정 링크 발송 ──→ 링크 클릭 ──→ 새 비밀번호 입력 ──→ 완료
```

### 7.2 과목 개설 · 강의 녹화 · STT · 괴리율 분석 플로우

```
[선생님: 과목 개설]
      │
      ├─ 과목명 입력 + 강의계획서(PDF) 업로드
      │
      └─ 과목코드 생성 ──→ 강의계획서 텍스트 추출(베스트에포트)
                         └─→ 학습 목표 구조화 + syllabusText 저장
                                      └─→ DB 저장

[강의 녹화]
      │
      ├─ 과목 선택 드롭다운
      ├─ 녹화 시작 (화면 + 음성 동시)
      └─ 녹화 종료 ──→ MP4 생성 ──→ S3 업로드
                              │
                    ┌─────────┴──────────┐
             [학생: 즉시 시청 가능]   [STT 변환 자동 트리거]
                                          │
                              청크 분할 (대용량 파일)
                                          │
                           Google Cloud Speech-to-Text 병렬 전송
                                          │
                           타임스탬프 기준 병합
                                          │
                        SSE 스트림 진행률 실시간 제공
                                          │
                        전체 스크립트 DB 저장 + 선생님 알림
                                          │
                        [괴리율 분석 자동 트리거]
                                          │
                     Gemini API: 스크립트 vs 학습목표/syllabusText 비교
                                          │
                        SSE 스트림 진행률 실시간 제공
                                          │
                        항목별 커버리지 점수 + 깊이 평가 저장
                                          │
                        선생님 대시보드 일치율 그래프 업데이트 + 알림
```

### 7.3 수강신청 플로우

```
[선생님: 과목코드 발급] ──→ 학생에게 코드 공유

[학생: 과목코드 입력]
      │
      └─ 수강신청 PENDING ──→ [선생님: 대기 목록 확인]
                                        │
                          ┌─────────────┴──────────────┐
                        승인                           거절
                          │                             │
               과목 접근 허용 + 학생 알림       접근 불가 + 학생 알림
```

### 7.4 Q&A 플로우

```
[학생: Q&A 작성]
      │
      ├─ 과목 선택 / 영상 선택 / 공개·비공개 선택
      └─ 질문 대상 선택
               │
      ┌────────┴────────┐
   AI 답변            강사 답변
      │                  │
 Gemini API          선생님 알림
 즉시 응답               │
      │          [선생님: 미해결 목록에서 확인]
      │                  │
      └────────┬─────────┘
               │
        답변 완료 → 학생 알림
               │
   [선생님: resolved 토글] ──→ 미해결 목록에서 제거
```

---

## 8. API 명세서

> 권한 표기: `PUBLIC` 인증 불필요 | `S` STUDENT | `T` TEACHER | `A` ADMIN

### 8.1 인증 API

| 메서드 | 경로 | 설명 | 권한 |
|--------|------|------|------|
| POST | `/api/v1/auth/signup/student` | 학생 회원가입 | PUBLIC |
| POST | `/api/v1/auth/signup/teacher` | 선생님 회원가입 (승인 대기) | PUBLIC |
| POST | `/api/v1/auth/login` | 로그인 → JWT 발급 | PUBLIC |
| POST | `/api/v1/auth/logout` | 로그아웃 (토큰 무효화) | S, T, A |
| POST | `/api/v1/auth/refresh` | Access Token 재발급 | S, T, A |
| GET | `/api/v1/auth/me` | 내 프로필 조회 | S, T, A |
| PUT | `/api/v1/auth/me` | 내 프로필 수정 | S, T |
| PUT | `/api/v1/auth/me/password` | 비밀번호 변경 (로그인 상태) | S, T |
| POST | `/api/v1/auth/password/reset-request` | 비밀번호 재설정 이메일 발송 | PUBLIC |
| POST | `/api/v1/auth/password/reset` | 비밀번호 재설정 (토큰 검증) | PUBLIC |

#### POST `/api/v1/auth/signup/student` Request Body
```json
{
  "name": "홍길동",
  "school": "서울중학교",
  "classInfo": "3반 15번",
  "phone": "010-1234-5678",
  "email": "student@example.com",
  "password": "password1234!"
}
```

#### POST `/api/v1/auth/signup/teacher` Request Body
```json
{
  "name": "김선생",
  "school": "서울중학교",
  "subject": "수학",
  "assignedClass": "3반",
  "phone": "010-9876-5432",
  "email": "teacher@example.com",
  "password": "password1234!"
}
```

#### POST `/api/v1/auth/login` Request Body / Response
```json
// Request
{ "email": "user@example.com", "password": "password1234!" }

// Response
{
  "accessToken": "eyJhbGci...",
  "refreshToken": "eyJhbGci...",
  "role": "STUDENT",
  "name": "홍길동"
}
```

---

### 8.2 학생 API

| 메서드 | 경로 | 설명 | 권한 |
|--------|------|------|------|
| GET | `/api/v1/student/courses` | 내 수강 과목 목록 | S |
| GET | `/api/v1/student/courses/{courseId}/lectures` | 과목별 강의 영상 목록 | S |
| GET | `/api/v1/student/courses/{courseId}/lectures/{lectureId}` | 강의 영상 상세 (Presigned URL) | S |
| POST | `/api/v1/student/enrollments` | 수강신청 (과목코드 입력) | S |
| GET | `/api/v1/student/enrollments` | 내 수강신청 현황 | S |

#### POST `/api/v1/student/enrollments` Request Body
```json
{ "courseCode": "MATH2024" }
```

---

### 8.3 선생님 API

| 메서드 | 경로 | 설명 | 권한 |
|--------|------|------|------|
| GET | `/api/v1/teacher/courses` | 내 과목 목록 + 일치율 데이터 | T |
| POST | `/api/v1/teacher/courses` | 과목 개설 (multipart: `name` + `syllabusFile`, optional `syllabusText`) | T |
| PUT | `/api/v1/teacher/courses/{courseId}` | 과목 정보 수정 | T |
| DELETE | `/api/v1/teacher/courses/{courseId}` | 과목 삭제 | T |
| POST | `/api/v1/teacher/courses/{courseId}/code/reissue` | 과목코드 재발급 | T |
| GET | `/api/v1/teacher/courses/{courseId}/enrollments` | 수강신청 대기 학생 목록 | T |
| PATCH | `/api/v1/teacher/courses/{courseId}/enrollments/{enrollId}` | 수강신청 승인/거절 | T |
| POST | `/api/v1/teacher/courses/{courseId}/lectures/start` | 녹화 세션 시작 | T |
| POST | `/api/v1/teacher/courses/{courseId}/lectures/stop` | 녹화 종료 + 영상 업로드 트리거 | T |
| GET | `/api/v1/teacher/courses/{courseId}/lectures` | 내 강의 영상 목록 | T |
| DELETE | `/api/v1/teacher/courses/{courseId}/lectures/{lectureId}` | 강의 영상 삭제 | T |
| GET | `/api/v1/teacher/courses/{courseId}/audit` | 과목 괴리율 분석 결과 | T |
| GET | `/api/v1/teacher/courses/{courseId}/qna/pending` | 미해결 Q&A 목록 | T |

#### PATCH 수강신청 승인/거절 Request Body
```json
{ "action": "APPROVE" }   // or "REJECT"
```

---

### 8.4 관리자 API

| 메서드 | 경로 | 설명 | 권한 |
|--------|------|------|------|
| GET | `/api/v1/admin/teachers/pending` | 승인 대기 선생님 목록 | A |
| PATCH | `/api/v1/admin/teachers/{userId}/approve` | 선생님 가입 승인 | A |
| PATCH | `/api/v1/admin/teachers/{userId}/reject` | 선생님 가입 거절 | A |
| GET | `/api/v1/admin/teachers` | 전체 선생님 목록 + 과목 목록 | A |
| GET | `/api/v1/admin/students` | 전체 학생 목록 | A |
| DELETE | `/api/v1/admin/users/{userId}` | 회원 강제 탈퇴 | A |
| GET | `/api/v1/admin/courses` | 전체 과목 접근 | A |

---

### 8.5 과목 · 수강 공통 API

| 메서드 | 경로 | 설명 | 권한 |
|--------|------|------|------|
| GET | `/api/v1/courses/{courseId}` | 과목 상세 정보 | S, T, A |
| GET | `/api/v1/courses/{courseId}/syllabus` | 강의계획서 조회 | S, T |
| GET | `/api/v1/courses/{courseId}/members` | 수강생 목록 | T, A |

---

### 8.6 Q&A API

| 메서드 | 경로 | 설명 | 권한 |
|--------|------|------|------|
| GET | `/api/v1/qna` | Q&A 목록 (과목·영상 필터, 비공개 제외) | S, T |
| POST | `/api/v1/qna` | Q&A 등록 | S |
| GET | `/api/v1/qna/{qnaId}` | Q&A 상세 조회 | S, T, A |
| PUT | `/api/v1/qna/{qnaId}` | Q&A 수정 (본인만) | S |
| DELETE | `/api/v1/qna/{qnaId}` | Q&A 삭제 (본인 or 관리자) | S, A |
| PATCH | `/api/v1/qna/{qnaId}/resolve` | 해결 완료 토글 | T |
| POST | `/api/v1/qna/{qnaId}/answer/ai` | AI 답변 요청 (Gemini API) | S |
| POST | `/api/v1/qna/{qnaId}/answer/teacher` | 선생님 직접 답변 등록 | T |
| PUT | `/api/v1/qna/{qnaId}/answer/{answerId}` | 답변 수정 | T |

#### POST `/api/v1/qna` Request Body
```json
{
  "courseId": 1,
  "lectureId": 3,
  "title": "미분 개념 질문",
  "content": "미분과 적분의 차이가 헷갈립니다.",
  "answerTarget": "AI",         // "AI" or "TEACHER"
  "isPublic": true
}
```

---

### 8.7 감사 · STT API

| 메서드 | 경로 | 설명 | 권한 |
|--------|------|------|------|
| POST | `/api/v1/audit/stt/{lectureId}` | STT 변환 수동 트리거 | T |
| GET | `/api/v1/audit/stt/{lectureId}/status` | STT 처리 상태 폴링 | T |
| GET | `/api/v1/audit/stt/{lectureId}/stream` | STT 진행률 SSE 스트림 | T |
| POST | `/api/v1/audit/stt/{lectureId}/chunks` | 청크 단위 STT 업로드 (내부) | T |
| GET | `/api/v1/audit/stt/{lectureId}/transcript` | 완성된 스크립트 조회 | T, A |
| POST | `/api/v1/audit/analyze/{lectureId}` | 괴리율 분석 트리거 | T |
| GET | `/api/v1/audit/analyze/{lectureId}/status` | 분석 처리 상태 폴링 | T |
| GET | `/api/v1/audit/analyze/{lectureId}/stream` | 분석 진행률 SSE 스트림 | T |
| GET | `/api/v1/audit/report/{lectureId}` | 강의별 괴리율 상세 리포트 | T, A |
| GET | `/api/v1/audit/report/course/{courseId}` | 과목 전체 괴리율 집계 (그래프용) | T, A |

#### GET `/api/v1/audit/report/{lectureId}` Response
```json
{
  "lectureId": 3,
  "lectureTitle": "2차시 - 미분의 기초",
  "overallScore": 82.5,
  "objectives": [
    {
      "objectiveId": 1,
      "content": "미분의 정의와 극한 개념을 설명할 수 있다",
      "coverageScore": 95,
      "depth": "THOROUGH",
      "coveredWell": "극한의 정의와 미분계수 설명 충분",
      "missing": "엡실론-델타 논법 미언급"
    },
    {
      "objectiveId": 2,
      "content": "기본 미분 공식을 적용할 수 있다",
      "coverageScore": 70,
      "depth": "ADEQUATE",
      "coveredWell": "거듭제곱 함수 미분 공식 설명",
      "missing": "삼각함수 미분 공식 누락"
    }
  ]
}
```

---

### 8.8 알림 API ✅ (추가 기능)

| 메서드 | 경로 | 설명 | 권한 |
|--------|------|------|------|
| GET | `/api/v1/notifications` | 내 알림 목록 (최신순) | S, T, A |
| GET | `/api/v1/notifications/unread-count` | 읽지 않은 알림 개수 | S, T, A |
| PATCH | `/api/v1/notifications/{id}/read` | 알림 읽음 처리 | S, T, A |
| PATCH | `/api/v1/notifications/read-all` | 전체 알림 읽음 처리 | S, T, A |
| DELETE | `/api/v1/notifications/{id}` | 알림 삭제 | S, T, A |

#### GET `/api/v1/notifications` Response
```json
[
  {
    "id": 10,
    "type": "STT_COMPLETED",
    "message": "'2차시 - 미분의 기초' STT 변환이 완료되었습니다.",
    "isRead": false,
    "createdAt": "2025-04-10T14:32:00"
  },
  {
    "id": 9,
    "type": "QNA_ANSWERED",
    "message": "질문 '미분 개념 질문'에 AI 답변이 등록되었습니다.",
    "isRead": true,
    "createdAt": "2025-04-10T13:10:00"
  }
]
```

#### 알림 타입 정의

| type | 발생 조건 | 수신자 |
|------|----------|--------|
| `ENROLLMENT_APPROVED` | 수강신청 승인 | STUDENT |
| `ENROLLMENT_REJECTED` | 수강신청 거절 | STUDENT |
| `QNA_ANSWERED` | Q&A 답변 등록 (AI·강사) | STUDENT |
| `STT_COMPLETED` | STT 변환 완료 | TEACHER |
| `AUDIT_COMPLETED` | 괴리율 분석 완료 | TEACHER |
| `TEACHER_APPROVED` | 선생님 가입 승인 | TEACHER |
| `TEACHER_REJECTED` | 선생님 가입 거절 | TEACHER |

---

## 9. 데이터베이스 스키마

```sql
-- 사용자
CREATE TABLE users (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  role           ENUM('STUDENT','TEACHER','ADMIN') NOT NULL,
  name           VARCHAR(50)  NOT NULL,
  email          VARCHAR(100) NOT NULL UNIQUE,
  password       VARCHAR(255) NOT NULL,
  phone          VARCHAR(20),
  school         VARCHAR(100),
  -- STUDENT 전용
  class_info     VARCHAR(20),
  -- TEACHER 전용
  subject        VARCHAR(50),
  assigned_class VARCHAR(20),
  status         ENUM('PENDING','APPROVED','REJECTED') DEFAULT 'APPROVED',
  created_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
);

-- 비밀번호 재설정 토큰
CREATE TABLE password_reset_tokens (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT       NOT NULL,
  token      VARCHAR(255) NOT NULL UNIQUE,
  expires_at DATETIME(6)  NOT NULL,
  used       BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (user_id) REFERENCES users(id)
);

-- 과목
CREATE TABLE courses (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  teacher_id  BIGINT       NOT NULL,
  title       VARCHAR(100) NOT NULL,
  course_code VARCHAR(20)  NOT NULL UNIQUE,
  syllabus_s3_key VARCHAR(512),
  created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  FOREIGN KEY (teacher_id) REFERENCES users(id)
);

-- 강의계획서 학습 목표
CREATE TABLE learning_objectives (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  course_id  BIGINT NOT NULL,
  seq        INT    NOT NULL,
  content    TEXT   NOT NULL,
  FOREIGN KEY (course_id) REFERENCES courses(id)
);

-- 수강신청
CREATE TABLE enrollments (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  course_id  BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  status     ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  FOREIGN KEY (course_id)  REFERENCES courses(id),
  FOREIGN KEY (student_id) REFERENCES users(id)
);

-- 강의 영상
CREATE TABLE lectures (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  course_id      BIGINT       NOT NULL,
  title          VARCHAR(200) NOT NULL,
  video_s3_key   VARCHAR(512),
  duration_sec   INT,
  stt_status     ENUM('PENDING','PROCESSING','COMPLETED','FAILED') DEFAULT 'PENDING',
  audit_status   ENUM('PENDING','PROCESSING','COMPLETED','FAILED') DEFAULT 'PENDING',
  created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (course_id) REFERENCES courses(id)
);

-- STT 스크립트
CREATE TABLE transcripts (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  lecture_id  BIGINT NOT NULL UNIQUE,
  full_text   LONGTEXT,
  created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (lecture_id) REFERENCES lectures(id)
);

-- 괴리율 분석 리포트
CREATE TABLE audit_reports (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  lecture_id       BIGINT         NOT NULL UNIQUE,
  overall_score    DECIMAL(5,2),
  created_at       DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (lecture_id) REFERENCES lectures(id)
);

-- 항목별 분석 결과
CREATE TABLE objective_results (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  report_id         BIGINT NOT NULL,
  objective_id      BIGINT NOT NULL,
  coverage_score    DECIMAL(5,2),
  depth             ENUM('SUPERFICIAL','ADEQUATE','THOROUGH'),
  covered_well      TEXT,
  missing           TEXT,
  FOREIGN KEY (report_id)    REFERENCES audit_reports(id),
  FOREIGN KEY (objective_id) REFERENCES learning_objectives(id)
);

-- Q&A
CREATE TABLE qna (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id    BIGINT       NOT NULL,
  course_id     BIGINT       NOT NULL,
  lecture_id    BIGINT,
  title         VARCHAR(200) NOT NULL,
  content       TEXT         NOT NULL,
  answer_target ENUM('AI','TEACHER') NOT NULL,
  is_public     BOOLEAN      NOT NULL DEFAULT TRUE,
  is_resolved   BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  FOREIGN KEY (student_id) REFERENCES users(id),
  FOREIGN KEY (course_id)  REFERENCES courses(id),
  FOREIGN KEY (lecture_id) REFERENCES lectures(id)
);

-- Q&A 답변
CREATE TABLE qna_answers (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  qna_id      BIGINT NOT NULL,
  author_id   BIGINT,
  answer_type ENUM('AI','TEACHER') NOT NULL,
  content     TEXT   NOT NULL,
  created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  FOREIGN KEY (qna_id)    REFERENCES qna(id),
  FOREIGN KEY (author_id) REFERENCES users(id)
);

-- 알림
CREATE TABLE notifications (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT       NOT NULL,
  type       VARCHAR(50)  NOT NULL,
  message    TEXT         NOT NULL,
  is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  FOREIGN KEY (user_id) REFERENCES users(id)
);
```

---

## 10. 프로젝트 구조

```
aiea/
├── frontend/
│   └── src/
│       ├── pages/
│       │   ├── student/        # Dashboard, CourseList, LectureView
│       │   ├── teacher/        # Dashboard, CourseManage, RecordPage, AuditReport
│       │   └── admin/          # TeacherApproval, UserList
│       ├── components/
│       │   ├── common/         # Navbar, Notification, Modal
│       │   ├── qna/            # QnaList, QnaForm, QnaDetail
│       │   └── audit/          # DeviationGauge, ObjectiveTable, SttProgress
│       └── api/                # axios 인스턴스 + API 호출 함수
│
├── backend/
│   └── src/main/java/com/aiea/
│       ├── controller/         # AuthController, StudentController, TeacherController
│       │                       # AdminController, QnaController, AuditController
│       │                       # NotificationController
│       ├── service/            # AuthService, CourseService, LectureService
│       │                       # EnrollmentService, QnaService, SttService
│       │                       # AuditService, ReportService, NotificationService
│       ├── client/             # GoogleSttClient, GeminiApiClient
│       ├── entity/             # User, Course, LearningObjective, Enrollment
│       │                       # Lecture, Transcript, AuditReport, ObjectiveResult
│       │                       # Qna, QnaAnswer, Notification, PasswordResetToken
│       ├── repository/         # (각 Entity 별 JpaRepository)
│       ├── dto/                # (Request / Response Record 클래스)
│       ├── model/              # AuditJobState (sealed), BiasCategory (sealed)
│       ├── security/           # JwtTokenProvider, JwtAuthFilter, SecurityConfig
│       └── exception/          # GlobalExceptionHandler, CustomExceptions
│
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/
│       └── V1__init_aiea.sql
│
├── docker-compose.yml
├── build.gradle.kts
├── Makefile
└── README.md
```

---

*최종 수정: 2025-04-10*
*버전: v1.0.0*
