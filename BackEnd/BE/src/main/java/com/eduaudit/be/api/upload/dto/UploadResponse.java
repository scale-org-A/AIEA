package com.eduaudit.be.api.upload.dto;

public record UploadResponse(
    String jobId,
    String status,
    int estimatedWaitSeconds,
    String pollingUrl
) {}
