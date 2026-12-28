# 2026-04-12 STT Error Feedback

## 요약
- STT 오류의 직접 원인은 Google Speech-to-Text API 호출 시 인증 주체가 없어 `403 PERMISSION_DENIED`가 발생한 것이다.
- 앱 내부에서는 STT 3회 재시도 후 동일 원인으로 최종 실패 처리되고 있다.

## 근거 (로그/코드)
- 런타임 로그에서 Google STT 응답이 `403 FORBIDDEN`으로 기록됨
  - `BackEnd/BE/.gradle-local/daemon/9.4.1/daemon-38876.out.log:3711`
  - `BackEnd/BE/.gradle-local/daemon/9.4.1/daemon-38876.out.log:3860`
- Google 응답 본문이 인증 미설정을 명시
  - `"Method doesn't allow unregistered callers ... Please use API Key ..."`  
  - `BackEnd/BE/.gradle-local/daemon/9.4.1/daemon-38876.out.log:3714`
  - `BackEnd/BE/.gradle-local/daemon/9.4.1/daemon-38876.out.log:3863`
- STT 재시도 로직이 3회 실패 후 예외 반환
  - `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/SttService.java:82`
  - `BackEnd/BE/src/main/java/com/eduaudit/be/service/audit/SttService.java:110`
- 현재 설정은 env 기반이며, 값 미설정 시 헤더가 비어 호출됨
  - `BackEnd/BE/src/main/resources/application.properties:28`
  - `BackEnd/BE/src/main/java/com/eduaudit/be/config/GoogleAiConfig.java:22`

## 원인 분석
1. `googleAiRestTemplate`는 `GOOGLE_API_KEY` 또는 `GOOGLE_ACCESS_TOKEN`이 있을 때만 인증 헤더를 추가한다.
2. 인증 헤더 없이 STT 엔드포인트(`speech:longrunningrecognize`)를 호출하면 Google이 403으로 차단한다.
3. 재시도는 네트워크 불안정에는 유효하지만, 인증 누락에는 동일 실패만 반복한다.

## 결론
- 이번 STT 실패는 코드 로직 결함보다 **운영 설정(인증 키/토큰 누락 또는 무효)** 이슈다.

## 권장 조치
- P0: 실행 환경에 `GOOGLE_API_KEY`(또는 `GOOGLE_ACCESS_TOKEN`)를 설정 후 재기동한다.
- P1: 앱 시작 시 `google.api-key`, `google.access-token` 모두 비어 있으면 경고 로그를 명시적으로 출력한다.
- P2: STT 실패 메시지에 `AUTH_MISSING_OR_INVALID` 같은 분류 코드를 포함해 사용자/운영자가 원인을 즉시 식별하게 한다.
- P3: `RestTemplate` DEBUG에서 대용량 base64 오디오 payload가 로그에 노출되지 않도록 로깅 레벨/필터를 조정한다.

## 참고
- `io.netty...netty-resolver-dns-native-macos` 경고는 DNS fallback 경고이며 이번 403 인증 실패의 직접 원인은 아님.
- `RuntimeConfigService.isDemoMode()` 관련 `@Autowired` 경고도 STT 실패의 직접 원인은 아님.
