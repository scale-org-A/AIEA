# OpenAI 전환: 답변 LLM + STT 마이그레이션 Task

## 목적
Google 기반 호출을 중단하고, 다음 2개 대상을 OpenAI로 전환한다.
- Q&A AI 답변 생성(`QnaAiAnswerService`)
- STT 변환(`SttService`)

이번 작업은 기능 동작 안정성과 운영 전환(환경변수/오류 메시지/테스트)까지 포함한다.

## 범위

### In Scope (이번 Task 포함)
- OpenAI 인증/엔드포인트 설정 추가
- Q&A 답변 LLM 호출 로직을 OpenAI API로 교체
- STT 호출 로직을 OpenAI transcription API로 교체
- 기존 재시도/로그/예외 처리 정책 정리
- 회귀 테스트 및 수동 스모크 테스트 시나리오 정비

### Out of Scope (이번 Task 제외)
- 감사 분석(`ComplianceService`)의 Gemini 제거/전환
- 프론트 UI 대규모 개편
- 모델 프롬프트 고도화(도메인 튜닝) 전면 작업

## 입력값 / 출력값

### 입력값
- OpenAI 인증키(`OPENAI_API_KEY`)
- Q&A 질문 제목/본문
- 강의 오디오 파일(기존 청크 분할 경로 포함)
- OpenAI 모델 설정값(LLM/STT)

### 출력값
- Q&A `targetType=AI` 생성/수정 시 OpenAI 기반 답변 저장
- 오디오 전사 결과가 기존 파이프라인 형식과 동일하게 반환
- 인증/호출 실패 시 원인 구분 가능한 에러 메시지 반환

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/resources/application.properties`
- `BackEnd/BE/src/main/resources/application-local.properties` (필요 시)
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/OpenAiConfig.java` (신규)
- `BackEnd/BE/src/main/java/com/eduaudit/be/config/GoogleAiConfig.java` (영향도 정리/축소)
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/qna/QnaAiAnswerService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/SttService.java`
- `BackEnd/BE/src/main/java/com/eduaudit/be/common/exception/GlobalExceptionHandler.java` (필요 시)
- `BackEnd/BE/src/test/java/com/eduaudit/be/api/student/StudentQnaServiceTest.java`
- `BackEnd/BE/src/test/java/com/eduaudit/be/service/audit/SttServiceTest.java` (신규 권장)

### 문서
- `docs/platform-pages-and-api.md` (AI/STT 공급자 설명 반영)
- `docs/tasks/2026-04-12_openai_llm_stt_migration_feature_task.md` (본 문서)

## 비수정 대상 파일
- 인증/인가 정책 전반
- 학생/강사 화면 레이아웃 변경
- 감사 점수 산출 프롬프트 정책

## 환경변수/설정안

### 신규 설정 (권장)
- `openai.api-key=${OPENAI_API_KEY:}`
- `openai.base-url=${OPENAI_BASE_URL:https://api.openai.com/v1}`
- `openai.qna.model=${OPENAI_QNA_MODEL:gpt-4.1-mini}`
- `openai.qna.temperature=${OPENAI_QNA_TEMPERATURE:0.2}`
- `openai.stt.model=${OPENAI_STT_MODEL:gpt-4o-mini-transcribe}`
- `openai.stt.language=${OPENAI_STT_LANGUAGE:ko}`
- `openai.request-timeout-ms=${OPENAI_REQUEST_TIMEOUT_MS:60000}`

### 운영 원칙
- 키는 `.env.local` 또는 실행 환경 변수로만 주입
- 소스 코드/문서에 실제 키 하드코딩 금지

## 구현 단계
1. OpenAI 공통 설정 클래스를 추가하고 `Authorization: Bearer` 헤더를 주입한다.
2. Q&A 답변 서비스의 Gemini 요청/응답 파싱을 OpenAI 요청/응답 스키마로 교체한다.
3. Q&A 답변 실패 사유를 다음으로 분리한다: 인증 실패, rate limit, 공급자 장애, 응답 파싱 실패.
4. STT 서비스에서 Google long-running operation + polling 로직을 제거한다.
5. STT는 기존 청크 분할/병렬 처리 구조를 유지하되, 각 청크를 OpenAI transcription endpoint로 전송하도록 교체한다.
6. STT 응답 텍스트 병합 규칙(청크 순서 보존)을 유지한다.
7. `Google AI 인증 정보가 설정되지 않았습니다`류 메시지를 OpenAI 기준으로 변경한다.
8. `StudentQnaServiceTest` 회귀 및 `SttService` 단위 테스트(성공/인증실패/429/5xx/빈응답) 추가한다.
9. 수동 스모크 테스트(LLM 1건, STT 1건)로 실제 공급자 연결을 검증한다.
10. 문서와 환경변수 가이드를 업데이트한다.

## 완료 조건
- Q&A AI 답변이 OpenAI를 통해 생성된다.
- STT 전사가 OpenAI를 통해 성공하고 기존 후속 파이프라인이 깨지지 않는다.
- 키 누락/키 오류/요청 한도/일시 장애 시 에러가 구분되어 로그 및 응답에서 확인 가능하다.
- 테스트와 수동 스모크 검증 결과가 남아 있다.

## 테스트 항목
1. `targetType=AI` 질문 생성 시 답변 본문 저장 확인
2. `targetType=AI` 질문 수정 시 답변 재생성/갱신 확인
3. `OPENAI_API_KEY` 누락 시 명확한 인증 오류 확인
4. 잘못된 키 사용 시 401/403 계열 처리 확인
5. STT 단일 파일 전사 성공 확인
6. STT 대용량 파일(청크 분할) 전사 성공 및 순서 유지 확인
7. 429/5xx 응답 시 재시도 정책 동작 확인
8. `cd BackEnd/BE && GRADLE_USER_HOME=.gradle-local ./gradlew test --tests "com.eduaudit.be.api.student.StudentQnaServiceTest" --tests "com.eduaudit.be.service.audit.SttServiceTest"`

## 의존성 / 주의사항
- OpenAI 모델별 비용/속도/한도 차이가 커서 운영 전 모델 고정값 합의가 필요하다.
- STT는 파일 형식/길이 제한이 있으므로 청크 길이(현재 정책)와 동시성 상한을 운영 환경에 맞게 조정해야 한다.
- 기존 Google 기반 `ComplianceService`는 이번 범위 밖이므로, Google 설정 제거는 후속 task에서 진행한다.
- 장애 대응을 위해 공급자 에러 원문을 로그에 남기되, 사용자 응답에는 민감정보를 노출하지 않는다.

## 진행 상태
- 2026-04-12: task 초안 작성
- 2026-04-12: Google -> OpenAI 전환 범위(답변 LLM, STT) 확정
