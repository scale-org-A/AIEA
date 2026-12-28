package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentEnrollmentCreateRequest;
import com.eduaudit.be.api.student.dto.StudentEnrollmentListResponse;
import com.eduaudit.be.api.student.dto.StudentEnrollmentResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/enrollments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class StudentEnrollmentController {

    private final StudentEnrollmentService studentEnrollmentService;

    @PostMapping
    public ResponseEntity<ApiResponse<StudentEnrollmentResponse>> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody @Valid StudentEnrollmentCreateRequest request
    ) {
        Long userId = Long.parseLong(userDetails.getUsername());
        StudentEnrollmentResponse response = studentEnrollmentService.createEnrollment(userId, request.courseCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<StudentEnrollmentListResponse>> list(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(studentEnrollmentService.listEnrollments(userId)));
    }
}
