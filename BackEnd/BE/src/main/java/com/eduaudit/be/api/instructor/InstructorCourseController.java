package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorCourseListResponse;
import com.eduaudit.be.api.instructor.dto.InstructorCourseResponse;
import com.eduaudit.be.api.instructor.dto.InstructorCourseUpdateRequest;
import com.eduaudit.be.api.instructor.dto.InstructorCourseUpdateResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/instructor")
@RequiredArgsConstructor
@PreAuthorize("hasRole('INSTRUCTOR')")
public class InstructorCourseController {

    private final InstructorCourseService instructorCourseService;

    @PostMapping(value = "/courses", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<InstructorCourseResponse>> createCourse(
            @RequestParam("name") String name,
            @RequestParam("syllabusFile") MultipartFile syllabusFile,
            @RequestParam(value = "syllabusText", required = false) String syllabusText,
            @RequestParam(value = "learningObjectives", required = false) List<String> learningObjectives,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = resolveUserId(userDetails);
        InstructorCourseResponse response = (learningObjectives == null || learningObjectives.isEmpty())
                ? instructorCourseService.createCourse(userId, name, syllabusFile, syllabusText)
                : instructorCourseService.createCourse(userId, name, syllabusFile, syllabusText, learningObjectives);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping("/courses")
    public ResponseEntity<ApiResponse<InstructorCourseListResponse>> listCourses(
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = resolveUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.ok(new InstructorCourseListResponse(
                instructorCourseService.listCourses(userId)
        )));
    }

    @PatchMapping("/courses/{courseId}")
    public ResponseEntity<ApiResponse<InstructorCourseUpdateResponse>> updateCourse(
            @PathVariable Long courseId,
            @RequestBody InstructorCourseUpdateRequest req,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = resolveUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.ok(instructorCourseService.updateCourse(userId, courseId, req)));
    }

    @DeleteMapping("/courses/{courseId}")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(
            @PathVariable Long courseId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = resolveUserId(userDetails);
        instructorCourseService.deleteCourse(userId, courseId);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    private Long resolveUserId(UserDetails userDetails) {
        if (userDetails == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "인증 정보가 올바르지 않습니다.");
        }

        try {
            return Long.parseLong(userDetails.getUsername());
        } catch (NumberFormatException e) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "인증 정보가 올바르지 않습니다.");
        }
    }
}
