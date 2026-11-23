package com.javalab.dto.response;

public record LessonCompletionDto(
        Long lessonId,
        boolean completed,
        int completedLessons,
        int totalLessons,
        int overallPercentage,
        int currentStreakDays,
        int todayMinutes
) {
}
