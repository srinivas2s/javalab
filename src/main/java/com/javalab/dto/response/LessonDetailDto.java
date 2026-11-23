package com.javalab.dto.response;

import com.javalab.domain.enums.Difficulty;

import java.util.List;

public record LessonDetailDto(
        Long id,
        String slug,
        Long topicId,
        String topicSlug,
        String topicTitle,
        String moduleName,
        Difficulty difficulty,
        String difficultyLabel,
        String title,
        String summary,
        int estimatedMinutes,
        int sortOrder,
        List<String> objectives,
        List<LessonSectionDto> sections,
        String knowledgeCheckPrompt,
        String knowledgeCheckCode,
        List<ChoiceOptionDto> knowledgeCheckOptions,
        boolean knowledgeCheckPassed,
        boolean completed,
        Long previousLessonId,
        String previousLessonTitle,
        Long nextLessonId,
        String nextLessonTitle,
        Long quizId,
        String quizTitle,
        boolean bookmarked,
        Long bookmarkId
) {
}
