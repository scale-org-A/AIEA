package com.eduaudit.be.api.admin;

import com.eduaudit.be.api.admin.dto.TeacherApprovalActionRequest;
import com.eduaudit.be.api.admin.dto.TeacherApprovalActionResponse;
import com.eduaudit.be.api.admin.dto.TeacherApprovalListResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/teachers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminTeacherApprovalController {

    private final AdminTeacherApprovalService adminTeacherApprovalService;

    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<TeacherApprovalListResponse>> getPendingTeachers() {
        return ResponseEntity.ok(ApiResponse.ok(adminTeacherApprovalService.getPendingTeachers()));
    }

    @PatchMapping("/approval")
    public ResponseEntity<ApiResponse<TeacherApprovalActionResponse>> processTeacherApproval(
            @Valid @RequestBody TeacherApprovalActionRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(adminTeacherApprovalService
                .processTeacherApproval(req.teacherId(), req.action())));
    }
}
