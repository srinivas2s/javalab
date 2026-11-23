package com.javalab.dto.response;

import java.time.Instant;

public record QuizAttemptSummaryDto(
        Long id,
        Long quizId,
        String quizTitle,
        Long topicId,
        String topicTitle,
        int score,
        int totalQuestions,
        int percentage,
        boolean passed,
        int durationSeconds,
        Instant submittedAt
) {
}
