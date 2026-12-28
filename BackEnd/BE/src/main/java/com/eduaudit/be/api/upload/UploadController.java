package com.eduaudit.be.api.upload;

import com.eduaudit.be.api.upload.dto.UploadResponse;
import com.eduaudit.be.common.dto.ApiResponse;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.common.util.FileValidator;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.job.JobStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.service.audit.AuditOrchestrator;
import com.eduaudit.be.service.audit.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {

    private final FileValidator fileValidator;
    private final AuditJobRepository auditJobRepository;
    private final UserRepository userRepository;
    private final AuditOrchestrator auditOrchestrator;
    private final FileService fileService;

    @PostMapping
    public ResponseEntity<ApiResponse<UploadResponse>> upload(
            @RequestParam("audio") MultipartFile audio,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "guidelineId", required = false) Long guidelineId,
            @AuthenticationPrincipal UserDetails userDetails) {

        fileValidator.validate(audio);

        User user = userRepository.findById(Long.parseLong(userDetails.getUsername()))
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        String jobId = UUID.randomUUID().toString();
        String jobTitle = (title != null && !title.isBlank())
                ? title
                : audio.getOriginalFilename();

        AuditJob job = AuditJob.builder()
                .jobId(jobId)
                .user(user)
                .status(JobStatus.QUEUED)
                .title(jobTitle)
                .originalFileName(audio.getOriginalFilename())
                .progress(0)
                .build();
        auditJobRepository.save(job);

        Path tempFile = fileService.saveMultipartToTemp(audio, jobId);
        auditOrchestrator.processAuditJob(jobId, tempFile, guidelineId);

        UploadResponse response = new UploadResponse(
                jobId, "QUEUED", 120, "/api/jobs/" + jobId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(response));
    }

}
