package com.eduaudit.be.api.job.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.eduaudit.be.domain.job.AuditJob;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record JobResponse(
        String jobId,
        String title,
        String status,
        int progress,
        LocalDateTime createdAt,
        LocalDateTime completedAt,
        ResultPayload result,
        ErrorInfo error
) {
    /** COMPLETED 상태일 때만 채워지는 결과 페이로드 */
    public record ResultPayload(String transcript, AuditResultDto audit) {}

    /** FAILED 상태일 때만 채워지는 에러 정보 */
    public record ErrorInfo(String code, String message) {}

    public static JobResponse from(AuditJob job, AuditResultDto auditResult) {
        ResultPayload result = auditResult != null
                ? new ResultPayload(job.getTranscription(), auditResult)
                : null;
        ErrorInfo error = job.getErrorMessage() != null
                ? new ErrorInfo("JOB_FAILED", job.getErrorMessage())
                : null;
        return new JobResponse(
                job.getJobId(),
                job.getTitle(),
                job.getStatus().name(),
                job.getProgress(),
                job.getCreatedAt(),
                job.getCompletedAt(),
                result,
                error
        );
    }
}
