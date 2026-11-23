package com.javalab.dto.response;

import java.time.Instant;

public record LessonSummaryDto(
        Long id,
        String slug,
        String title,
        int sortOrder,
        int estimatedMinutes,
        String summary,
        boolean completed,
        boolean inProgress,
        Instant lastViewedAt
) {
}
