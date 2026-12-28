package com.eduaudit.be.api.student;

import com.eduaudit.be.api.student.dto.StudentQnaListResponse;
import com.eduaudit.be.api.student.dto.StudentQnaResolvedRequest;
import com.eduaudit.be.api.student.dto.StudentQnaResolvedResponse;
import com.eduaudit.be.api.student.dto.StudentQnaUpsertResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import com.eduaudit.be.common.util.SafeMediaTypeResolver;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/student/qna")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class StudentQnaController {

    private final StudentQnaService studentQnaService;

    @GetMapping
    public ResponseEntity<ApiResponse<StudentQnaListResponse>> list(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long courseId) {
        Long userId = Long.parseLong(userDetails.getUsername());
        StudentQnaListResponse response = studentQnaService.list(userId, page, size, courseId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<StudentQnaUpsertResponse>> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("title") String title,
            @RequestParam("content") String content,
            @RequestParam("courseId") Long courseId,
            @RequestParam(value = "lectureId", required = false) Long lectureId,
            @RequestParam(value = "targetType", required = false) String targetType,
            @RequestParam(value = "visibility", required = false) String visibility,
            @RequestParam(value = "attachment", required = false) MultipartFile attachment) {
        Long userId = Long.parseLong(userDetails.getUsername());
        StudentQnaUpsertResponse response = studentQnaService.create(
                userId,
                title,
                content,
                courseId,
                lectureId,
                targetType,
                visibility,
                attachment
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PatchMapping(value = "/{qnaId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<StudentQnaUpsertResponse>> update(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long qnaId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long lectureId,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String visibility,
            @RequestParam(value = "attachment", required = false) MultipartFile attachment,
            @RequestParam(defaultValue = "false") boolean removeAttachment) {
        Long userId = Long.parseLong(userDetails.getUsername());
        StudentQnaUpsertResponse response = studentQnaService.update(
                userId, qnaId, title, content, courseId, lectureId, targetType, visibility, attachment, removeAttachment
        );
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PatchMapping("/{qnaId}/resolved")
    public ResponseEntity<ApiResponse<StudentQnaResolvedResponse>> updateResolved(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long qnaId,
            @RequestBody @Valid StudentQnaResolvedRequest request
    ) {
        Long userId = Long.parseLong(userDetails.getUsername());
        StudentQnaResolvedResponse response = studentQnaService.updateResolved(userId, qnaId, request.resolved());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/{qnaId}/attachment")
    public ResponseEntity<ByteArrayResource> downloadAttachment(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long qnaId) {
        Long userId = Long.parseLong(userDetails.getUsername());
        StudentQnaService.AttachmentDownload attachment = studentQnaService.getAttachment(userId, qnaId);

        ByteArrayResource body = new ByteArrayResource(attachment.data());
        return ResponseEntity.ok()
                .contentType(SafeMediaTypeResolver.resolve(attachment.contentType(), "application/octet-stream"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + attachment.fileName() + "\"")
                .cacheControl(CacheControl.noStore())
                .contentLength(attachment.data().length)
                .body(body);
    }
}
