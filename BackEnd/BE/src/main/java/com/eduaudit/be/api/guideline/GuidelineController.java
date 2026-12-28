package com.eduaudit.be.api.guideline;

import com.eduaudit.be.api.guideline.dto.GuidelineListResponse;
import com.eduaudit.be.api.guideline.dto.GuidelineRequest;
import com.eduaudit.be.api.guideline.dto.GuidelineResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/guidelines")
@RequiredArgsConstructor
public class GuidelineController {

    private final GuidelineService guidelineService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<GuidelineListResponse.GuidelineSummary>>> getGuidelines(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(guidelineService.getGuidelines(page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<GuidelineResponse>> getGuideline(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(guidelineService.getGuideline(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GuidelineResponse>> createGuideline(
            @Valid @RequestBody GuidelineRequest req,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long adminId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(guidelineService.createGuideline(req, adminId)));
    }
}
