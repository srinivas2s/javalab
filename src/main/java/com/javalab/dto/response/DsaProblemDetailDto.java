package com.javalab.dto.response;

import java.time.Instant;
import java.util.List;

public record DsaProblemDetailDto(
        Long id,
        String slug,
        String title,
        String category,
        String difficulty,
        int estimatedMinutes,
        String description,
        List<DsaExampleDto> examples,
        String hintText,
        String starterCode,
        String savedCode,
        String status,
        List<DsaSubmissionSummaryDto> recentSubmissions
) {
}
