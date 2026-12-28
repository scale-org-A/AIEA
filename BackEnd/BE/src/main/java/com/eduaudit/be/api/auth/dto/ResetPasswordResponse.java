package com.eduaudit.be.api.auth.dto;

public record ResetPasswordResponse(String message) {
    public static ResetPasswordResponse success() {
        return new ResetPasswordResponse("비밀번호가 재설정되었습니다. 새 비밀번호로 로그인해주세요.");
    }
}
