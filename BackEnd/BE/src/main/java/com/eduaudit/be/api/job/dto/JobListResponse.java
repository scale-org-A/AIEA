package com.eduaudit.be.api.job.dto;

import java.util.List;

public record JobListResponse(List<JobSummary> jobs, PaginationInfo pagination) {}
