package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorDeviationResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostCreateResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostDetailResponse;
import com.eduaudit.be.api.instructor.dto.InstructorSttInspectionResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostStatusResponse;
import com.eduaudit.be.api.instructor.dto.InstructorPostUpdateRequest;
import com.eduaudit.be.api.instructor.dto.InstructorPostUpdateResponse;
import com.eduaudit.be.api.instructor.dto.InstructorRecentPostsResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/instructor")
@RequiredArgsConstructor
@PreAuthorize("hasRole('INSTRUCTOR')")
public class InstructorPostController {

    private final InstructorPostService instructorPostService;

    @PostMapping(value = "/posts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<InstructorPostCreateResponse>> createPost(
            @RequestParam("title") String title,
            @RequestParam("content") String content,
            @RequestParam("courseId") Long courseId,
            @RequestParam(value = "learningObjectives", required = false) List<String> learningObjectives,
            @RequestParam("recordingFile") MultipartFile recordingFile,
            @RequestParam(value = "supplementaryFiles", required = false) MultipartFile[] supplementaryFiles,
            @RequestParam(value = "syllabusText", required = false) String syllabusText,
            @RequestParam(value = "syllabusFile", required = false) MultipartFile syllabusFile,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        InstructorPostCreateResponse response = instructorPostService.createPost(
                userId, title, content, courseId, learningObjectives, recordingFile
        );
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(response));
    }

    @GetMapping("/posts/{postId}/status")
    public ResponseEntity<ApiResponse<InstructorPostStatusResponse>> getStatus(
            @PathVariable Long postId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(instructorPostService.getStatus(userId, postId)));
    }

    @GetMapping("/posts/{postId}")
    public ResponseEntity<ApiResponse<InstructorPostDetailResponse>> getPostDetail(
            @PathVariable Long postId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(instructorPostService.getPostDetail(userId, postId)));
    }

    @PostMapping("/posts/{postId}/stt-inspection")
    public ResponseEntity<ApiResponse<InstructorSttInspectionResponse>> inspectStt(
            @PathVariable Long postId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(instructorPostService.recalculateGapRate(userId, postId)));
    }

    @PostMapping("/posts/{postId}/gap-rate/recalculate")
    public ResponseEntity<ApiResponse<InstructorSttInspectionResponse>> recalculateGapRate(
            @PathVariable Long postId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(instructorPostService.recalculateGapRate(userId, postId)));
    }

    @PatchMapping("/posts/{postId}")
    public ResponseEntity<ApiResponse<InstructorPostUpdateResponse>> updatePost(
            @PathVariable Long postId,
            @RequestBody InstructorPostUpdateRequest req,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(instructorPostService.updatePost(userId, postId, req)));
    }

    @DeleteMapping("/posts/{postId}")
    public ResponseEntity<ApiResponse<Void>> deletePost(
            @PathVariable Long postId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        instructorPostService.deletePost(userId, postId);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @GetMapping("/posts/recent")
    public ResponseEntity<ApiResponse<InstructorRecentPostsResponse>> getRecent(
            @RequestParam(defaultValue = "10") int limit,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(instructorPostService.getRecent(userId, limit)));
    }

    @GetMapping("/dashboard/deviation")
    public ResponseEntity<ApiResponse<InstructorDeviationResponse>> getDeviation(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long courseId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(
                instructorPostService.getDeviation(userId, from, to, courseId)
        ));
    }
}
