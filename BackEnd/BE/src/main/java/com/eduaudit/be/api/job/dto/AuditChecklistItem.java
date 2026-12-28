package com.eduaudit.be.api.job.dto;

public record AuditChecklistItem(String topic, boolean found, String evidence, int score) {}
