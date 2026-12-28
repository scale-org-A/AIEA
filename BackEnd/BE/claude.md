# 프로젝트: AI 기반 교육과정 준수 및 품질 감사 엔진 — Backend

## 개요
교육 현장의 수업 음성을 녹음 → Google Cloud Speech-to-Text 변환 → 교육과정 가이드라인 준수 여부를 Gemini API로 감사하는 시스템의 백엔드.
이 저장소는 모노레포(AIEA/) 구조이며, 백엔드는 BackEnd/BE/ 디렉토리에 위치한다.
프론트엔드(React Native)는 FrontEnd/ 디렉토리에서 별도로 개발된다.
사용자 역할:
- INSTRUCTOR: 강사. 수업 녹음 업로드, 감사 결과 조회/관리.
- STUDENT: 학생. 수업 감사 결과 열람, 맞춤형 학습 기능(추후 확장).
- ADMIN: 관리자. 가이드라인 관리, 전체 사용자/수업 관리.

## 기술 스택
- Framework: Spring Boot 3.3 (Java 17)
- Build: Gradle (Groovy)
- ORM: Spring Data JPA + Hibernate
- Database: PostgreSQL 15
- Async: @Async + ThreadPoolTaskExecutor (비동기 작업 처리)
- Cache/Session: Redis 7
- AI: Google Cloud Speech-to-Text (STT), Gemini API (검증)
- Auth: Spring Security + JWT (access 1h + refresh 7d)
- Logging: SLF4J + Logback
- Validation: Jakarta Validation
- API 문서: SpringDoc OpenAPI (Swagger)

## 프로젝트 경로 규칙
- Spring Boot 루트: BackEnd/BE/
- 베이스 패키지: com.eduaudit.be
- 메인 클래스: com.eduaudit.be.BeApplication
- API 명세서: ../../docs/api-spec.md (모노레포 루트의 docs/)
- 설정 파일: application.properties (yml 아님)

## API 명세서
프론트엔드와 합의된 공통 API 명세서는 `../../docs/api-spec.md`에 있다.
모든 엔드포인트 구현 시 반드시 이 명세서를 참조하여 요청/응답 형식을 정확히 맞출 것.
명세서를 읽을 때는 절대경로 또는 상대경로로 접근:
- 상대: ../../docs/api-spec.md
- 또는 find 명령으로 검색: find ../.. -name "api-spec.md"

## 아키텍처 원칙
1. 오디오 업로드는 반드시 비동기 처리 (@Async)
    - POST /api/upload → jobId 즉시 반환 (202 Accepted)
    - @Async 메서드가 백그라운드에서 STT + 검증 수행
    - 클라이언트는 GET /api/jobs/{jobId}로 폴링
2. Google Cloud Speech-to-Text 호출 기반 STT 처리
    - ffmpeg로 10분 단위 청크 분할
    - 청크별 병렬 STT (CompletableFuture, 동시 3개)
    - 타임스탬프 기반 텍스트 병합
3. 임시 파일 관리
    - 저장 경로: System.getProperty("java.io.tmpdir") + "/edu-audit/"
    - 처리 완료 즉시 삭제 (성공/실패 모두 finally 블록)
4. 보안
    - API Key는 application.properties + 환경변수로만 관리
    - 파일 업로드: magic bytes + 확장자 이중 검증, 10MB 제한
5. 역할 기반 접근 제어 (RBAC)
    - INSTRUCTOR: 녹음 업로드, 본인 감사 결과 조회, 가이드라인 목록 조회
    - STUDENT: 본인에게 공유된 감사 결과 열람 (업로드 불가)
    - ADMIN: 가이드라인 CRUD, 전체 사용자/작업 관리
    - 회원가입 시 role 필드로 역할 선택 (INSTRUCTOR 또는 STUDENT)
    - ADMIN 계정은 회원가입으로 생성 불가 (시스템에서 직접 생성)

## 패키지 구조
src/main/java/com/eduaudit/be/
├── BeApplication.java                    # 메인 클래스 (이미 존재)
├── config/
│   ├── SecurityConfig.java               # Spring Security 설정
│   ├── AsyncConfig.java                  # @Async 스레드풀 설정
│   ├── WebConfig.java                    # CORS, 인터셉터
│   ├── GoogleAiConfig.java               # Google API RestTemplate 설정
│   └── JpaConfig.java                    # @EnableJpaAuditing
├── domain/
│   ├── user/
│   │   ├── User.java                     # Entity
│   │   ├── UserRole.java                 # Enum (INSTRUCTOR, STUDENT, ADMIN)
│   │   └── UserRepository.java
│   ├── job/
│   │   ├── AuditJob.java                 # Entity
│   │   ├── JobStatus.java                # Enum
│   │   └── AuditJobRepository.java
│   └── guideline/
│       ├── Guideline.java                # Entity
│       └── GuidelineRepository.java
├── api/
│   ├── auth/
│   │   ├── AuthController.java
│   │   ├── AuthService.java
│   │   └── dto/
│   │       ├── RegisterRequest.java
│   │       ├── LoginRequest.java
│   │       ├── RefreshRequest.java
│   │       ├── TokenResponse.java
│   │       └── UserResponse.java
│   ├── upload/
│   │   ├── UploadController.java
│   │   └── dto/
│   │       └── UploadResponse.java
│   ├── job/
│   │   ├── JobController.java
│   │   └── dto/
│   │       ├── JobResponse.java
│   │       ├── JobListResponse.java
│   │       └── PaginationResponse.java
│   └── guideline/
│       ├── GuidelineController.java
│       └── dto/
│           ├── GuidelineRequest.java
│           ├── GuidelineResponse.java
│           └── GuidelineListResponse.java
├── service/
│   ├── audit/
│   │   ├── AuditOrchestrator.java        # @Async 비동기 오케스트레이터
│   │   ├── SttService.java               # Google Cloud Speech-to-Text 연동
│   │   ├── ComplianceService.java        # Gemini API 검증
│   │   └── FileService.java              # 파일 검증, 분할, 정리
│   └── prompt/
│       ├── AuditPromptBuilder.java       # Gemini 프롬프트 빌더
│       ├── GuidelineSchema.java          # 가이드라인 타입 + 샘플
│       └── PromptVersion.java            # 프롬프트 버전 관리
├── security/
│   ├── JwtProvider.java
│   ├── JwtAuthenticationFilter.java
│   └── UserDetailsServiceImpl.java
└── common/
├── dto/
│   └── ApiResponse.java              # 공통 응답 래퍼
├── exception/
│   ├── AppException.java
│   ├── ErrorCode.java
│   └── GlobalExceptionHandler.java
└── util/
└── FileValidator.java            # Magic bytes 검증

src/main/resources/
├── application.properties                # 기본 설정
├── application-local.properties          # 로컬 개발용
├── static/
└── templates/
## 응답 형식 (모든 엔드포인트 공통)
```text
// 성공
{ "success": true, "data": { ... } }
// 실패
{ "success": false, "error": { "code": "ERROR_CODE", "message": "..." } }
```
ApiResponse<T> 제네릭 클래스로 구현. 모든 컨트롤러는 ResponseEntity<ApiResponse<T>>를 반환.

## 코딩 컨벤션
- Java 17 기능 활용 (record, sealed, text block, pattern matching)
- DTO는 Java record로 선언
- Lombok: @Getter, @Builder, @RequiredArgsConstructor만 사용. @Data 금지
- Entity에 @Setter 금지, 비즈니스 메서드로 상태 변경
- System.out.println 금지 → SLF4J log 사용
- 컨트롤러는 얇게: 요청 검증 → 서비스 호출 → 응답 변환
- 예외는 AppException throw → GlobalExceptionHandler가 처리
- 역할 검증은 @PreAuthorize("hasRole('INSTRUCTOR')") 등으로 메서드 레벨에서 처리
- Entity 간 접근 권한 체크는 서비스 레이어에서 수행

## 서브에이전트 병렬 실행 규칙
- **infra-architect**: Entity, 설정, build.gradle, Docker
- **api-developer**: Controller, DTO, Security, 예외 처리
- **worker-developer**: @Async 오케스트레이터, STT/Gemini 서비스, 파일 처리
- **prompt-engineer**: Gemini 프롬프트, 가이드라인 스키마

## 순차 의존성
infra-architect (Entity/설정) → api-developer + worker-developer (병렬) → 통합
prompt-engineer는 다른 에이전트와 병렬 가능.
