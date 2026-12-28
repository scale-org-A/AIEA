# 2026-04-13 P0-C 프론트/대시보드 플로우 재구현 Task

## 목적
- 강사 UI를 새 계약에 맞춰 `과목 생성 -> 녹화/포스팅 -> 상태 확인 -> 대시보드 반영` 흐름으로 정리한다.

## 소유 범위 (병렬 안전)
- `FrontEnd/client/src/pages/DashboardPage.tsx`
- `FrontEnd/client/src/pages/InstructorRecordingPage.tsx`
- `FrontEnd/client/src/services/instructorService.ts`
- `FrontEnd/client/src/services/instructorPostService.ts`
- 관련 타입/컴포넌트

## 비소유 범위
- 백엔드 서비스/엔티티
- 문서

## 핵심 규칙
- `weeklyPlanText`, `주차별 TXT`, `.txt 파일` 전제 UI 금지
- 프론트는 응답 필드 계약만 신뢰한다
- `courseCode`, `name`, `learningObjectives`, post status, deviation 표시 중심으로 정리한다

## 구현 항목
1. 과목 생성 폼 정리
   - `name`
   - `syllabusFile`
   - optional `syllabusText`
2. 생성 성공 후 과목 카드/목록에 `courseCode`와 `learningObjectives` 표시
3. 녹화 페이지에서 선택 과목 정보를 명확히 노출
4. 포스팅 생성 이후 상태 조회/괴리율 결과 표시 정리
5. 대시보드 deviation 데이터가 최신 분석 결과를 반영하도록 화면 상태 정리

## 완료 기준
- 과목 생성 후 바로 녹화 페이지로 이어지는 흐름이 자연스럽다
- `.txt` 관련 문구나 전제가 화면에 남아 있지 않다
- 강사 대시보드에서 최근 분석 상태와 deviation을 확인할 수 있다

## 테스트
1. 과목 생성 요청이 올바른 multipart로 전송되는지 확인
2. 녹화 업로드 후 상태/오류 표시 확인
3. 대시보드 빌드 통과
4. `npm run build`

## 진행 상태
- 2026-04-13: 병렬 분할 task 작성
## 추가 결과
- 2026-04-13: `InstructorRecordingPage`, `InstructorPostEditPage`에 동적 학습목표 입력 UI를 추가했다.
- 공통 `LearningObjectiveEditor` 컴포넌트를 도입해 추가/삭제/빈 값 제거 동작을 일관되게 맞췄다.
- 포스팅 작성 화면은 선택 과목의 현재 학습목표를 기본값으로 보여주고, 수정 화면은 저장된 학습목표를 불러와 편집 가능하게 했다.
- 괴리율 상세 카드에는 `overallAlignment` 기반 계산식과 `analysisMessage`를 함께 노출하도록 보강했다.
- 타입/서비스 계층도 새 응답 구조에 맞게 확장했다.

## 추가 개선점
- 현재 대시보드 상세 패널은 목표별 `keywordScore`, `similarityScore`까지 깊게 드러내지 않으므로, 필요 시 별도 확장 카드가 있으면 해석이 더 쉬워진다.
- 학습목표 입력 길이 제한, 중복 경고, 드래그 정렬 같은 UX 보강 여지가 있다.
- Vite 최종 번들 빌드는 이 환경에서 `spawn EPERM`으로 직접 확인하지 못했으므로, 로컬 CI나 실제 프런트 런타임에서 한 번 더 확인하는 것이 안전하다.

## �߰� ��� 2
- 2026-04-13: �л� ���� �� ȭ�鿡�� ���̴� `�������� �ҷ��� �� �����ϴ�` ���´� ����Ʈ ���� �帧 ������ �ƴ϶� �鿣�� video endpoint �� `Content-Type` �Ľ� ������ Ȯ���ߴ�.
- ����Ʈ�� ���� `videoBroken` �帧���� ��ָ� �����ϰ� �־���, �̹� ���� �м� ����� �������� ���Ŀ��� HTTP status �� �޽����� �� ����ȭ�� �� �ִ� �ٰŸ� Ȯ���ߴ�.

## �߰� ������ 2
- `fetchStudentPostVideoBlob` ���� 403, 404, 500 �� �����ؼ� `���� ����`, `���� ����`, `���� ó�� ����` �� ������ �����ָ� ����� ������ �� ��������.
