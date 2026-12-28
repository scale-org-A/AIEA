# 로그아웃 기능 구현

## 목적
사용자가 헤더의 역할 표시 컴포넌트 옆에 로그아웃 버튼을 통해 안전하게 로그아웃할 수 있도록 구현

## 범위

### Backend
- POST /auth/logout 엔드포인트 구현
- 토큰 무효화 (Redis 블랙리스트) 또는 세션 처리
- 성공 응답 반환 (status: 200 OK)

### Frontend
- authService.ts에 logout 함수 추가
- AppLayout.tsx의 역할 표시 옆에 로그아웃 버튼 추가
- 버튼 클릭 시 → logout API 호출 → 토큰 제거 → 로그인 페이지로 리다이렉트

## 입력값 / 출력값

### Backend - POST /auth/logout
**입력:**
- Authorization header: Bearer {accessToken}

**출력:**
```json
{
  "success": true,
  "data": {
    "message": "Successfully logged out"
  }
}
```

### Frontend - logout()
**입력:** 없음 (현재 토큰 자동 사용)

**출력:** void (실행 후 로그인 페이지로 이동)

## 수정 대상 파일

### Backend
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthController.java` - logout 메서드 추가
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/AuthService.java` - logout 비즈니스 로직
- `BackEnd/BE/src/main/java/com/eduaudit/be/api/auth/dto/` - LogoutResponse.java (필요시)

### Frontend
- `FrontEnd/client/src/services/authService.ts` - logout 함수 추가
- `FrontEnd/client/src/components/layout/AppLayout.tsx` - 로그아웃 버튼 UI 추가
- `FrontEnd/client/src/stores/authStore.ts` - logout 후 상태 초기화 (필요시)

## 비수정 대상 파일
- 라우팅 설정 (이미 로그인 페이지로의 리다이렉팅 구조 존재)
- SecurityConfig (기존 설정 유지)

## 구현 단계

1. **Backend Task**
   - logout 엔드포인트 추가
   - 토큰 무효화 로직 구현
   - 테스트 가능하도록 정상 응답 반환

2. **Frontend Task**
   - authService.logout() 구현 (API 호출)
   - AppLayout에 로그아웃 버튼 UI 추가 (역할 표시 옆)
   - 버튼 클릭 시 logout 호출 후 로그인 페이지로 네비게이션

## 완료 조건
- Backend: /auth/logout 엔드포인트 정상 작동, 200 OK 응답
- Frontend: 헤더에 로그아웃 버튼 표시, 클릭 시 로그인 페이지로 이동
- 로그아웃 후 다시 로그인 페이지에서 새로운 로그인 가능

## 테스트 항목
1. 로그아웃 버튼 클릭 → API 호출 확인 (개발자 도구 Network)
2. 로그아웃 후 → 로그인 페이지 표시 확인
3. 로그아웃 후 → 토큰 제거 확인 (localStorage 확인)
4. 토큰 제거 후 → 대시보드 접근 불가 확인 (리다이렉트)

## 의존성 / 주의사항
- Backend는 Redis 또는 다른 토큰 무효화 메커니즘 선택
- Frontend는 기존 useNavigate 사용
- authStore에서 로그인 정보 초기화 필수
- CORS 설정 확인 (logout 요청이 정상 처리되도록)

## �߰� ��� 2
- 2026-04-13: access token �⺻ ���� �ð��� 30��(`1800000ms`)���� �����ϰ�, `JWT_ACCESS_EXPIRATION` ȯ�溯���� ���� ȯ�濡�� �������� �� �ְ� �ݿ��ߴ�.
- ���� �α׾ƿ� ��ư �ܿ� ������ ��Ż �ÿ��� �α׾ƿ��� ����ǵ��� `pagehide`/`beforeunload` ��� ���� ���� ó���� �߰��ߴ�.
- ������ ���� �������� ���� ��������Ʈ ����� �õ��� �� �ֵ��� `fetch(..., { keepalive: true })` ����� �α׾ƿ� ȣ���� �����ߴ�.
- ���� ���� ���� ���� ������ ����ȭ�� ���� �α׾ƿ��� ������ ��Ż �α׾ƿ��� ���� ��θ� ����ϵ��� �����.

## �߰� ������ 2
- ������ ��Ż �α׾ƿ��� ������ ���� ��Ȳ���� best-effort �̹Ƿ�, ��Ʈ��ũ �������� 100% ��������� �ʴ´�.
- ���� refresh token ȸ��, ����̽��� ���� ��ȸ, ��ü ���� �α׾ƿ� ������� Ȯ���ϸ� ����� �� ��������.
