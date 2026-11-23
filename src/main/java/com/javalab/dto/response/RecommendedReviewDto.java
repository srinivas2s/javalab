package com.javalab.dto.response;

public record RecommendedReviewDto(
        Long topicId,
        String topicSlug,
        String topicTitle,
        Long lessonId,
        Long quizId,
        String reason,
        String badgeLabel,
        Integer accuracyPercentage,
        int missedCount
) {
}
