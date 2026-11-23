package com.javalab.dto.response;

import com.javalab.domain.enums.ExerciseType;

import java.util.List;

public record ExerciseQuestionDto(
        Long id,
        int sortOrder,
        ExerciseType exerciseType,
        String exerciseTypeLabel,
        String prompt,
        String codeSnippet,
        List<ChoiceOptionDto> options,
        String answerHint,
        boolean bookmarked,
        Long bookmarkId
) {
}
