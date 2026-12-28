package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorEnrollmentActionRequest;
import com.eduaudit.be.api.instructor.dto.InstructorEnrollmentActionResponse;
import com.eduaudit.be.api.instructor.dto.InstructorEnrollmentListResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/instructor/courses/{courseId}/enrollments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('INSTRUCTOR')")
public class InstructorEnrollmentController {

    private final InstructorEnrollmentService instructorEnrollmentService;

    @GetMapping
    public ResponseEntity<ApiResponse<InstructorEnrollmentListResponse>> listPending(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long courseId
    ) {
        Long userId = Long.parseLong(userDetails.getUsername());
        InstructorEnrollmentListResponse response = instructorEnrollmentService.listPending(userId, courseId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PatchMapping("/{enrollmentId}")
    public ResponseEntity<ApiResponse<InstructorEnrollmentActionResponse>> decide(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long courseId,
            @PathVariable Long enrollmentId,
            @RequestBody @Valid InstructorEnrollmentActionRequest request
    ) {
        Long userId = Long.parseLong(userDetails.getUsername());
        InstructorEnrollmentActionResponse response = instructorEnrollmentService.decide(
                userId,
                courseId,
                enrollmentId,
                request.action(),
                request.reason()
        );
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
