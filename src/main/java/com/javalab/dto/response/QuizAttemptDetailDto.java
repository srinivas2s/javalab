package com.javalab.dto.response;

import java.time.Instant;
import java.util.List;

public record QuizAttemptDetailDto(
        Long id,
        Long quizId,
        String quizTitle,
        Long topicId,
        String topicSlug,
        String topicTitle,
        int score,
        int totalQuestions,
        int percentage,
        boolean passed,
        int passPercentage,
        int durationSeconds,
        Instant submittedAt,
        List<QuizQuestionResultDto> results
) {
}
