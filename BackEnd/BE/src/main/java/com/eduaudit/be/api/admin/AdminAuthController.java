package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.AdminLoginRequest;
import com.eduaudit.be.api.auth.dto.AuthResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody AdminLoginRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(adminAuthService.login(req)));
    }
}
