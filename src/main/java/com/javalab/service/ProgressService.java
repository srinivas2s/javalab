package com.javalab.service;

import com.javalab.domain.entity.Lesson;
import com.javalab.domain.entity.LessonProgress;
import com.javalab.domain.entity.Quiz;
import com.javalab.domain.entity.QuizAttempt;
import com.javalab.domain.entity.QuizAttemptAnswer;
import com.javalab.domain.entity.StudyActivity;
import com.javalab.domain.entity.UserPreference;
import com.javalab.domain.enums.LessonStatus;
import com.javalab.domain.enums.StudyActivityType;
import com.javalab.dto.response.DailyStudyPointDto;
import com.javalab.dto.response.MissedQuestionDto;
import com.javalab.dto.response.ProgressSummaryDto;
import com.javalab.dto.response.QuizAttemptSummaryDto;
import com.javalab.dto.response.RecommendedReviewDto;
import com.javalab.dto.response.TopicSummaryDto;
import com.javalab.repository.LessonProgressRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizAttemptAnswerRepository;
import com.javalab.repository.QuizAttemptRepository;
import com.javalab.repository.StudyActivityRepository;
import com.javalab.repository.UserPreferenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Service
public class ProgressService {

    private final CurriculumService curriculumService;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final QuizAttemptAnswerRepository answerRepository;
    private final StudyActivityRepository studyActivityRepository;
    private final UserPreferenceRepository preferenceRepository;

    public ProgressService(
            CurriculumService curriculumService,
            LessonRepository lessonRepository,
            LessonProgressRepository lessonProgressRepository,
            QuizAttemptRepository quizAttemptRepository,
            QuizAttemptAnswerRepository answerRepository,
            StudyActivityRepository studyActivityRepository,
            UserPreferenceRepository preferenceRepository) {
        this.curriculumService = curriculumService;
        this.lessonRepository = lessonRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
        this.studyActivityRepository = studyActivityRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @Transactional(readOnly = true)
    public ProgressSummaryDto getProgressSummary(Long userId) {
        List<TopicSummaryDto> topicProgress = curriculumService.listTopics(userId, null, null, null, null);
        List<Lesson> allLessons = lessonRepository.findAllWithTopicOrderByRoadmap();
        List<LessonProgress> progresses = lessonProgressRepository.findAllWithLessonByUserIdOrderByLastViewedDesc(userId);
        List<QuizAttempt> attempts = quizAttemptRepository.findAllWithQuizByUserIdOrderBySubmittedAtDesc(userId);
        List<QuizAttemptAnswer> incorrectAnswers = answerRepository.findIncorrectWithDetailsByUserId(userId);
        List<StudyActivity> allActivities = studyActivityRepository.findByUserIdOrderByActivityDateDesc(userId);

        int dailyGoalMinutes = preferenceRepository.findByUserId(userId)
                .map(UserPreference::getDailyGoalMinutes)
                .orElse(20);

        Map<Long, LessonProgress> progressByLesson = new HashMap<>();
        for (LessonProgress lp : progresses) {
            progressByLesson.put(lp.getLesson().getId(), lp);
        }

        int completedLessons = (int) progresses.stream()
                .filter(lp -> lp.getStatus() == LessonStatus.COMPLETED)
                .count();
        int totalLessons = allLessons.size();
        int overallPercentage = totalLessons == 0 ? 0 : (int) Math.round((completedLessons * 100.0) / totalLessons);

        int completedTopics = (int) topicProgress.stream()
                .filter(t -> "COMPLETED".equals(t.status()))
                .count();

        Set<Long> passedQuizIds = new LinkedHashSet<>();
        int percentageSum = 0;
        for (QuizAttempt attempt : attempts) {
            if (attempt.isPassed()) {
                passedQuizIds.add(attempt.getQuiz().getId());
            }
            percentageSum += attempt.getPercentage();
        }
        int averageQuizScore = attempts.isEmpty() ? 0 : (int) Math.round(percentageSum / (double) attempts.size());

        LocalDate today = LocalDate.now();
        int totalStudyMinutes = 0;
        int todayMinutes = 0;
        TreeSet<LocalDate> activeDates = new TreeSet<>();
        Map<LocalDate, List<StudyActivity>> byDate = new HashMap<>();

        for (StudyActivity activity : allActivities) {
            totalStudyMinutes += activity.getMinutesSpent();
            if (activity.getActivityDate().equals(today)) {
                todayMinutes += activity.getMinutesSpent();
            }
            activeDates.add(activity.getActivityDate());
            byDate.computeIfAbsent(activity.getActivityDate(), k -> new ArrayList<>()).add(activity);
        }

        int dailyGoalPercentage = dailyGoalMinutes <= 0
                ? 0
                : Math.min(100, (int) Math.round((todayMinutes * 100.0) / dailyGoalMinutes));

        int currentStreak = calculateCurrentStreak(activeDates, today);
        int bestStreak = calculateBestStreak(activeDates);

        List<DailyStudyPointDto> weeklyActivity = new ArrayList<>();
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            List<StudyActivity> dayActivities = byDate.getOrDefault(day, List.of());
            int mins = dayActivities.stream().mapToInt(StudyActivity::getMinutesSpent).sum();
            int lessonsCount = (int) dayActivities.stream()
                    .filter(a -> a.getActivityType() == StudyActivityType.LESSON_COMPLETED)
                    .count();
            int quizzesCount = (int) dayActivities.stream()
                    .filter(a -> a.getActivityType() == StudyActivityType.QUIZ_ATTEMPTED)
                    .count();
            String label = day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
            weeklyActivity.add(new DailyStudyPointDto(day, label, mins, lessonsCount, quizzesCount));
        }

        List<QuizAttemptSummaryDto> recentAttempts = attempts.stream()
                .limit(8)
                .map(a -> new QuizAttemptSummaryDto(
                        a.getId(),
                        a.getQuiz().getId(),
                        a.getQuiz().getTitle(),
                        a.getQuiz().getTopic().getId(),
                        a.getQuiz().getTopic().getTitle(),
                        a.getScore(),
                        a.getTotalQuestions(),
                        a.getPercentage(),
                        a.isPassed(),
                        a.getDurationSeconds(),
                        a.getSubmittedAt()
                ))
                .toList();

        List<MissedQuestionDto> missedQuestions = buildMissedQuestions(incorrectAnswers);
        List<RecommendedReviewDto> recommendedReviews = buildRecommendations(topicProgress, incorrectAnswers, attempts);

        Lesson continueLesson = resolveContinueLesson(allLessons, progresses, progressByLesson);

        return new ProgressSummaryDto(
                completedLessons,
                totalLessons,
                overallPercentage,
                completedTopics,
                topicProgress.size(),
                passedQuizIds.size(),
                attempts.size(),
                averageQuizScore,
                totalStudyMinutes,
                todayMinutes,
                dailyGoalMinutes,
                dailyGoalPercentage,
                currentStreak,
                bestStreak,
                weeklyActivity,
                topicProgress,
                recentAttempts,
                recommendedReviews,
                missedQuestions,
                continueLesson == null ? null : continueLesson.getId(),
                continueLesson == null ? null : continueLesson.getTitle(),
                continueLesson == null ? null : continueLesson.getTopic().getTitle(),
                continueLesson == null ? null : continueLesson.getSummary(),
                continueLesson == null ? null : continueLesson.getEstimatedMinutes()
        );
    }

    public int calculateCurrentStreak(Set<LocalDate> activeDates, LocalDate today) {
        if (activeDates.isEmpty()) {
            return 0;
        }
        LocalDate cursor = activeDates.contains(today) ? today : today.minusDays(1);
        if (!activeDates.contains(cursor)) {
            return 0;
        }
        int streak = 0;
        while (activeDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    public int calculateBestStreak(TreeSet<LocalDate> activeDates) {
        if (activeDates.isEmpty()) {
            return 0;
        }
        int best = 0;
        int current = 0;
        LocalDate prev = null;
        for (LocalDate date : activeDates) {
            if (prev != null && prev.plusDays(1).equals(date)) {
                current++;
            } else {
                current = 1;
            }
            best = Math.max(best, current);
            prev = date;
        }
        return best;
    }

    private Lesson resolveContinueLesson(
            List<Lesson> allLessons,
            List<LessonProgress> progresses,
            Map<Long, LessonProgress> progressByLesson) {
        for (LessonProgress lp : progresses) {
            if (lp.getStatus() == LessonStatus.IN_PROGRESS) {
                return lp.getLesson();
            }
        }
        for (Lesson lesson : allLessons) {
            LessonProgress lp = progressByLesson.get(lesson.getId());
            if (lp == null || lp.getStatus() != LessonStatus.COMPLETED) {
                return lesson;
            }
        }
        return allLessons.isEmpty() ? null : allLessons.get(0);
    }

    private List<MissedQuestionDto> buildMissedQuestions(List<QuizAttemptAnswer> incorrectAnswers) {
        Map<Long, MissedQuestionDto> unique = new LinkedHashMap<>();
        for (QuizAttemptAnswer answer : incorrectAnswers) {
            Long exId = answer.getExercise().getId();
            if (!unique.containsKey(exId)) {
                QuizAttempt attempt = answer.getAttempt();
                Quiz quiz = attempt.getQuiz();
                unique.put(exId, new MissedQuestionDto(
                        exId,
                        quiz.getId(),
                        quiz.getTitle(),
                        quiz.getTopic().getTitle(),
                        answer.getExercise().getPrompt(),
                        attempt.getId(),
                        attempt.getSubmittedAt()
                ));
            }
            if (unique.size() >= 8) {
                break;
            }
        }
        return new ArrayList<>(unique.values());
    }

    private List<RecommendedReviewDto> buildRecommendations(
            List<TopicSummaryDto> topics,
            List<QuizAttemptAnswer> incorrectAnswers,
            List<QuizAttempt> attempts) {

        Map<Long, Integer> missedByTopic = new HashMap<>();
        for (QuizAttemptAnswer answer : incorrectAnswers) {
            Long topicId = answer.getAttempt().getQuiz().getTopic().getId();
            missedByTopic.merge(topicId, 1, Integer::sum);
        }

        Map<Long, Integer> latestScoreByTopic = new HashMap<>();
        for (QuizAttempt attempt : attempts) {
            latestScoreByTopic.putIfAbsent(attempt.getQuiz().getTopic().getId(), attempt.getPercentage());
        }

        List<RecommendedReviewDto> recs = new ArrayList<>();
        for (TopicSummaryDto topic : topics) {
            int missed = missedByTopic.getOrDefault(topic.id(), 0);
            Integer latestScore = latestScoreByTopic.get(topic.id());
            if (missed > 0 || (latestScore != null && latestScore < 70)) {
                String reason = latestScore != null && latestScore < 70
                        ? "Latest quiz score was " + latestScore + "% — review core examples and retry."
                        : missed + " missed practice question" + (missed == 1 ? "" : "s") + " to reinforce.";
                recs.add(new RecommendedReviewDto(
                        topic.id(),
                        topic.slug(),
                        topic.title(),
                        topic.firstLessonId(),
                        topic.quizId(),
                        reason,
                        "Needs Practice",
                        latestScore,
                        missed
                ));
            } else if ("IN_PROGRESS".equals(topic.status())) {
                recs.add(new RecommendedReviewDto(
                        topic.id(),
                        topic.slug(),
                        topic.title(),
                        topic.firstLessonId(),
                        topic.quizId(),
                        "You started this topic (" + topic.completedLessonCount() + "/" + topic.lessonCount() + " lessons done).",
                        "In Progress",
                        topic.bestQuizPercentage(),
                        0
                ));
            }
        }

        recs.sort(Comparator
                .comparingInt(RecommendedReviewDto::missedCount).reversed()
                .thenComparing(r -> r.accuracyPercentage() == null ? 100 : r.accuracyPercentage()));
        return recs.stream().limit(4).toList();
    }
}
