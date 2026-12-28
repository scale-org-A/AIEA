package com.eduaudit.be.api.student.dto;

import java.time.OffsetDateTime;

public record StudentLectureVideoResponse(
        Long lectureId,
        String playbackUrl,
        OffsetDateTime expiresAt
) {
}
