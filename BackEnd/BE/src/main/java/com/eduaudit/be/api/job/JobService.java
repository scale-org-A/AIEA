package com.eduaudit.be.api.job;

import com.eduaudit.be.api.job.dto.*;
import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import com.eduaudit.be.domain.job.AuditJob;
import com.eduaudit.be.domain.job.AuditJobRepository;
import com.eduaudit.be.domain.job.JobStatus;
import com.eduaudit.be.domain.user.User;
import com.eduaudit.be.domain.user.UserRepository;
import com.eduaudit.be.domain.user.UserRole;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JobService {

    private final AuditJobRepository auditJobRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public JobResponse getJob(String jobId, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        AuditJob job = auditJobRepository.findByJobId(jobId)
                .orElseThrow(() -> new AppException(ErrorCode.JOB_NOT_FOUND));

        if (user.getRole() != UserRole.ADMIN
                && !job.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.JOB_ACCESS_DENIED);
        }

        AuditResultDto auditResult = parseAuditResult(job);
        return JobResponse.from(job, auditResult);
    }

    public JobListResponse getJobs(Long userId, int page, int size, String status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        int clampedSize = Math.min(size, 50);
        PageRequest pageable = PageRequest.of(page, clampedSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        // status 파라미터 유효성 검증 (IllegalArgumentException → GlobalExceptionHandler에서 400 처리)
        JobStatus jobStatus = null;
        if (status != null && !status.equalsIgnoreCase("all")) {
            try {
                jobStatus = JobStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new AppException(ErrorCode.VALIDATION_ERROR,
                        "유효하지 않은 status 값입니다: " + status);
            }
        }

        Page<AuditJob> jobPage;
        if (user.getRole() == UserRole.ADMIN) {
            jobPage = jobStatus != null
                    ? auditJobRepository.findByStatus(jobStatus, pageable)
                    : auditJobRepository.findAll(pageable);
        } else {
            jobPage = jobStatus != null
                    ? auditJobRepository.findByUserAndStatus(user, jobStatus, pageable)
                    : auditJobRepository.findByUser(user, pageable);
        }

        var jobs = jobPage.getContent().stream()
                .map(job -> {
                    AuditResultDto ar = parseAuditResult(job);
                    return new JobSummary(
                            job.getId(),
                            job.getJobId(), job.getTitle(), job.getStatus().name(),
                            ar != null ? ar.compliance() : null,
                            ar != null ? ar.overallScore() : null,
                            job.getCreatedAt(), job.getCompletedAt()
                    );
                }).toList();

        return new JobListResponse(jobs, new PaginationInfo(
                jobPage.getNumber(), jobPage.getSize(),
                jobPage.getTotalElements(), jobPage.getTotalPages()
        ));
    }

    private AuditResultDto parseAuditResult(AuditJob job) {
        if (job.getAuditResult() == null) return null;
        try {
            return objectMapper.readValue(job.getAuditResult(), AuditResultDto.class);
        } catch (JacksonException e) {
            log.warn("Failed to parse audit result for job {}", job.getJobId());
            return null;
        }
    }
}
