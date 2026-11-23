package com.javalab.dto.response;

import java.util.List;

public record QuizDetailDto(
        QuizSummaryDto quiz,
        List<ExerciseQuestionDto> questions,
        List<QuizAttemptSummaryDto> recentAttempts
) {
}
