package com.javalab.dto.response;

import java.time.Instant;

public record MissedQuestionDto(
        Long exerciseId,
        Long quizId,
        String quizTitle,
        String topicTitle,
        String prompt,
        Long lastAttemptId,
        Instant lastSubmittedAt
) {
}
