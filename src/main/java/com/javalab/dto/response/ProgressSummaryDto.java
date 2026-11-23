package com.javalab.dto.response;

import java.util.List;

public record ProgressSummaryDto(
        int completedLessons,
        int totalLessons,
        int overallPercentage,
        int completedTopics,
        int totalTopics,
        int quizzesPassed,
        int totalQuizAttempts,
        int averageQuizScore,
        int totalStudyMinutes,
        int todayMinutes,
        int dailyGoalMinutes,
        int dailyGoalPercentage,
        int currentStreakDays,
        int bestStreakDays,
        List<DailyStudyPointDto> weeklyActivity,
        List<TopicSummaryDto> topicProgress,
        List<QuizAttemptSummaryDto> recentAttempts,
        List<RecommendedReviewDto> recommendedReviews,
        List<MissedQuestionDto> missedQuestions,
        Long continueLessonId,
        String continueLessonTitle,
        String continueTopicTitle,
        String continueLessonSummary,
        Integer continueLessonMinutes
) {
}
