package com.javalab.dto.response;

public record DsaProblemSummaryDto(
        Long id,
        String slug,
        String title,
        String category,
        String difficulty,
        int sortOrder,
        int estimatedMinutes,
        String status,
        int attemptCount
) {
}
