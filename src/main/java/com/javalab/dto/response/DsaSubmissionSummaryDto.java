package com.javalab.dto.response;

import java.time.Instant;

public record DsaSubmissionSummaryDto(
        Long id,
        String status,
        int passedTests,
        int totalTests,
        long executionMs,
        Instant submittedAt
) {
}
