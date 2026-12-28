package com.eduaudit.be.api.instructor;

import com.eduaudit.be.api.instructor.dto.InstructorQnaAnswerRequest;
import com.eduaudit.be.api.instructor.dto.InstructorQnaAnswerResponse;
import com.eduaudit.be.api.instructor.dto.InstructorQnaListResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import com.eduaudit.be.common.util.SafeMediaTypeResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/instructor/qna")
@RequiredArgsConstructor
@PreAuthorize("hasRole('INSTRUCTOR')")
public class InstructorQnaController {

    private final InstructorQnaService instructorQnaService;

    @GetMapping
    public ResponseEntity<ApiResponse<InstructorQnaListResponse>> list(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Boolean resolved
    ) {
        Long userId = Long.parseLong(userDetails.getUsername());
        InstructorQnaListResponse response = instructorQnaService.list(userId, page, size, courseId, resolved);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PatchMapping("/{qnaId}/answer")
    public ResponseEntity<ApiResponse<InstructorQnaAnswerResponse>> answer(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long qnaId,
            @RequestBody InstructorQnaAnswerRequest request
    ) {
        Long userId = Long.parseLong(userDetails.getUsername());
        String answerContent = request != null ? request.answerContent() : null;
        InstructorQnaAnswerResponse response = instructorQnaService.answer(userId, qnaId, answerContent);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/{qnaId}/attachment")
    public ResponseEntity<ByteArrayResource> downloadAttachment(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long qnaId
    ) {
        Long userId = Long.parseLong(userDetails.getUsername());
        InstructorQnaService.AttachmentDownload attachment = instructorQnaService.getAttachment(userId, qnaId);
        ByteArrayResource body = new ByteArrayResource(attachment.data());
        return ResponseEntity.ok()
                .contentType(SafeMediaTypeResolver.resolve(attachment.contentType(), "application/octet-stream"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + attachment.fileName() + "\"")
                .cacheControl(CacheControl.noStore())
                .contentLength(attachment.data().length)
                .body(body);
    }
}
