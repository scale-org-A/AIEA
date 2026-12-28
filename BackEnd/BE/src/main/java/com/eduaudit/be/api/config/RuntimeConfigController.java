package com.eduaudit.be.api.config;

import com.eduaudit.be.api.config.dto.RuntimeConfigResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class RuntimeConfigController {

    private final RuntimeConfigService runtimeConfigService;

    @GetMapping("/runtime")
    public ResponseEntity<ApiResponse<RuntimeConfigResponse>> getRuntimeConfig() {
        return ResponseEntity.ok(ApiResponse.ok(new RuntimeConfigResponse(runtimeConfigService.isDemoMode())));
    }
}
