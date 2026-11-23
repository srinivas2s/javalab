package com.javalab.dto.response;

import com.javalab.domain.enums.Difficulty;

public record TopicSummaryDto(
        Long id,
        String slug,
        String title,
        String moduleName,
        int moduleOrder,
        int sortOrder,
        String description,
        Difficulty difficulty,
        String difficultyLabel,
        int estimatedMinutes,
        Long prerequisiteTopicId,
        String prerequisiteTitle,
        String prerequisiteSlug,
        String accentColor,
        int lessonCount,
        int completedLessonCount,
        String status,
        Long firstLessonId,
        Long quizId,
        Integer bestQuizPercentage,
        boolean bookmarked,
        Long bookmarkId
) {
    public int completionPercentage() {
        if (lessonCount <= 0) {
            return 0;
        }
        return (int) Math.round((completedLessonCount * 100.0) / lessonCount);
    }
}
