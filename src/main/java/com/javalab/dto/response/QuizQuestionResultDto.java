package com.javalab.dto.response;

import com.javalab.domain.enums.ExerciseType;

import java.util.List;

public record QuizQuestionResultDto(
        Long exerciseId,
        int sortOrder,
        ExerciseType exerciseType,
        String exerciseTypeLabel,
        String prompt,
        String codeSnippet,
        List<ChoiceOptionDto> options,
        String submittedAnswer,
        String correctAnswer,
        boolean correct,
        String explanation,
        boolean bookmarked,
        Long bookmarkId
) {
}
