package com.eduaudit.be.api.instructor.dto;

import java.time.LocalDateTime;
import java.util.List;

public record InstructorDeviationResponse(
        Summary summary,
        List<SeriesItem> series
) {
    public record Summary(
            int lectureCount,
            int avgAlignmentScore,
            int avgGapRate
    ) {
    }

    public record SeriesItem(
            Long postId,
            String lectureTitle,
            LocalDateTime recordedAt,
            int alignmentScore,
            int gapRate
    ) {
    }
}
