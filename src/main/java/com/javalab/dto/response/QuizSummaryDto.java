package com.javalab.dto.response;

import com.javalab.domain.enums.Difficulty;

public record QuizSummaryDto(
        Long id,
        String slug,
        Long topicId,
        String topicSlug,
        String topicTitle,
        Difficulty difficulty,
        String difficultyLabel,
        String title,
        String description,
        int passPercentage,
        int estimatedMinutes,
        int questionCount,
        int attemptCount,
        Integer bestPercentage,
        boolean latestPassed
) {
}
