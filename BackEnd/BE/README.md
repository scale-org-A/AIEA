# AIEA Backend — AI 기반 교육과정 준수 감사 엔진

Spring Boot 3/4 기반 백엔드. 수업 음성을 녹음 → Google Cloud Speech-to-Text 변환 → Gemini API로 교육과정 가이드라인 준수 여부를 감사합니다.

## 기술 스택

- Java 17 / Spring Boot 4
- PostgreSQL 15 + Redis 7
- Google Cloud Speech-to-Text (STT) + Gemini API (감사)
- JWT 인증 (access 1h / refresh 7d)

## 사전 요구사항

| 항목 | 버전 |
|------|------|
| Java | 17+ |
| Docker | 20+ |
| ffmpeg | 최신 (PATH 등록 필수) |

## 환경변수

| 변수 | 필수 | 설명 |
|------|------|------|
| `GOOGLE_API_KEY` | ✅ | Google API 키 |
| `GOOGLE_ACCESS_TOKEN` | 선택 | Cloud Speech-to-Text 호출용 OAuth Access Token |
| `JWT_SECRET` | ✅ | JWT 서명 키 (256비트 이상, 예: 32자 이상 랜덤 문자열) |

## 실행 방법

### 1. Docker로 PostgreSQL + Redis 기동

```bash
# 모노레포 루트에서 실행
cd ../../
docker-compose up -d
```

### 2. 환경변수 설정

IntelliJ → Run Configuration → Environment Variables:
```
GOOGLE_API_KEY=your-google-api-key
GOOGLE_ACCESS_TOKEN=your-google-access-token
JWT_SECRET=your-super-secret-key-min-32-chars-here
```

또는 터미널:
```bash
export GOOGLE_API_KEY=your-google-api-key
export GOOGLE_ACCESS_TOKEN=your-google-access-token
export JWT_SECRET=your-super-secret-key-min-32-chars-here
```

### 3. 애플리케이션 실행 (로컬 프로파일)

```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

또는 IntelliJ에서:
- Active Profiles: `local`
- Run → BeApplication

> `local` 프로파일: `ddl-auto=create-drop`, SQL 로그 활성화

### 4. API 문서 확인

실행 후 브라우저에서:
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/api-docs

## 프로젝트 구조

```
src/main/java/com/eduaudit/be/
├── api/               # Controller + DTO
│   ├── auth/          # 인증 (register, login, refresh)
│   ├── upload/        # 오디오 업로드 (202 비동기)
│   ├── job/           # 감사 작업 조회/목록
│   └── guideline/     # 가이드라인 CRUD
├── config/            # Spring 설정 (Security, Async, JPA...)
├── domain/            # Entity + Repository
├── security/          # JWT Provider + Filter
├── service/
│   ├── audit/         # Orchestrator, STT, Compliance, File
│   └── prompt/        # Gemini 감사 프롬프트 빌더
└── common/            # ApiResponse, ErrorCode, 예외 처리
```

## 주요 API

| Method | URL | 인증 | 설명 |
|--------|-----|------|------|
| POST | `/api/auth/register` | ✕ | 회원가입 (INSTRUCTOR/STUDENT) |
| POST | `/api/auth/login` | ✕ | 로그인 |
| POST | `/api/auth/refresh` | ✕ | 토큰 갱신 |
| POST | `/api/admin/auth/login` | ✕ | 관리자 로그인 |
| POST | `/api/upload` | INSTRUCTOR/ADMIN | 오디오 업로드 → 202 + jobId |
| GET | `/api/jobs/{jobId}` | 인증 필요 | 감사 작업 상태 조회 |
| GET | `/api/jobs` | 인증 필요 | 감사 작업 목록 (페이징) |
| GET | `/api/guidelines` | 인증 필요 | 가이드라인 목록 |
| POST | `/api/guidelines` | ADMIN | 가이드라인 생성 |

## 감사 파이프라인

```
POST /api/upload
  → 202 Accepted (jobId 반환)
  → @Async 백그라운드 처리 시작
    QUEUED → PROCESSING(10%)
           → STT_COMPLETE(60%) [Google Cloud Speech-to-Text]
           → ANALYZING(80%)   [Gemini API]
           → COMPLETED(100%)  or FAILED

GET /api/jobs/{jobId}  ← 클라이언트 폴링
```

## 파일 업로드 제약

- 최대 크기: 10MB
- 허용 형식: `.mp3`, `.m4a`, `.webm`
- 검증: Magic bytes + 확장자 이중 검증
- 대용량 파일: ffmpeg로 10분 단위 청크 자동 분할

## 역할(Role)별 권한

| 기능 | INSTRUCTOR | STUDENT | ADMIN |
|------|-----------|---------|-------|
| 회원가입 | ✅ | ✅ | ✕ (시스템 생성만) |
| 오디오 업로드 | ✅ | ✕ | ✅ |
| 본인 작업 조회 | ✅ | ✅ (공유된 것) | ✅ (전체) |
| 가이드라인 조회 | ✅ | ✅ | ✅ |
| 가이드라인 생성 | ✕ | ✕ | ✅ |

## 관리자 계정 정책

- 관리자 계정은 공개 회원가입을 제공하지 않는다.
- 관리자 인증은 `POST /api/admin/auth/login`만 노출한다.
- 관리자 계정 생성은 시드 데이터, 운영자 직접 생성, 내부 스크립트 같은 별도 운영 절차로 관리한다.
