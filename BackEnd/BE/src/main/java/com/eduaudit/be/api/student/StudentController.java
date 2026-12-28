package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentCourseDetailResponse;
import com.eduaudit.be.api.student.dto.StudentCourseListResponse;
import com.eduaudit.be.api.student.dto.StudentCoursePostsResponse;
import com.eduaudit.be.api.student.dto.StudentLectureVideoResponse;
import com.eduaudit.be.common.util.SafeMediaTypeResolver;
import com.eduaudit.be.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class StudentController {

    private final StudentService studentService;

    @GetMapping("/courses")
    public ResponseEntity<ApiResponse<StudentCourseListResponse>> getCourses(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(studentService.getCourses(userId, page, size)));
    }

    @GetMapping("/courses/{courseId}")
    public ResponseEntity<ApiResponse<StudentCourseDetailResponse>> getCourseDetail(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long courseId) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(studentService.getCourseDetail(userId, courseId)));
    }

    @GetMapping("/courses/{courseId}/posts")
    public ResponseEntity<ApiResponse<StudentCoursePostsResponse>> getCoursePosts(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long courseId) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(studentService.getCoursePosts(userId, courseId)));
    }

    @GetMapping("/lectures/{lectureId}/video")
    public ResponseEntity<ApiResponse<StudentLectureVideoResponse>> getLectureVideo(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long lectureId) {
        Long userId = Long.parseLong(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.ok(studentService.getLectureVideo(userId, lectureId)));
    }

    @GetMapping("/posts/{postId}/video")
    public ResponseEntity<ByteArrayResource> getPostVideo(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long postId) {
        Long userId = Long.parseLong(userDetails.getUsername());
        StudentService.PostVideoData video = studentService.getPostVideo(userId, postId);
        ByteArrayResource body = new ByteArrayResource(video.bytes());

        return ResponseEntity.ok()
                .contentType(SafeMediaTypeResolver.resolve(video.contentType(), "video/webm"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + video.filename() + "\"")
                .cacheControl(CacheControl.noStore())
                .contentLength(video.bytes().length)
                .body(body);
    }
}
