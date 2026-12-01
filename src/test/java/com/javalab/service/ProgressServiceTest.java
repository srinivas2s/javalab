package com.javalab.service;

import com.javalab.repository.LessonProgressRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizAttemptAnswerRepository;
import com.javalab.repository.QuizAttemptRepository;
import com.javalab.repository.StudyActivityRepository;
import com.javalab.repository.UserPreferenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    @Mock private CurriculumService curriculumService;
    @Mock private LessonRepository lessonRepository;
    @Mock private LessonProgressRepository lessonProgressRepository;
    @Mock private QuizAttemptRepository quizAttemptRepository;
    @Mock private QuizAttemptAnswerRepository answerRepository;
    @Mock private StudyActivityRepository studyActivityRepository;
    @Mock private UserPreferenceRepository preferenceRepository;

    private ProgressService progressService;

    @BeforeEach
    void setUp() {
        progressService = new ProgressService(
                curriculumService,
                lessonRepository,
                lessonProgressRepository,
                quizAttemptRepository,
                answerRepository,
                studyActivityRepository,
                preferenceRepository
        );
    }

    @Test
    void streakCalculationReflectsRealActiveDates() {
        LocalDate today = LocalDate.of(2026, 11, 25);

        assertEquals(0, progressService.calculateCurrentStreak(Set.of(), today));
        assertEquals(3, progressService.calculateCurrentStreak(
                Set.of(today, today.minusDays(1), today.minusDays(2)), today));
        // Still holds streak if active yesterday (day isn't over yet)
        assertEquals(2, progressService.calculateCurrentStreak(
                Set.of(today.minusDays(1), today.minusDays(2)), today));
        // Streak resets to 0 when inactive both today and yesterday
        assertEquals(0, progressService.calculateCurrentStreak(
                Set.of(today.minusDays(2), today.minusDays(3)), today));

        TreeSet<LocalDate> history = new TreeSet<>(Set.of(
                today.minusDays(10), today.minusDays(9), today.minusDays(8), today.minusDays(7),
                today.minusDays(1), today
        ));
        assertEquals(4, progressService.calculateBestStreak(history));
    }

    @Test
    void newLearnerGetsHonestZeroDataSummary() {
        when(curriculumService.listTopics(1L, null, null, null, null)).thenReturn(List.of());
        when(lessonRepository.findAllWithTopicOrderByRoadmap()).thenReturn(List.of());
        when(lessonProgressRepository.findAllWithLessonByUserIdOrderByLastViewedDesc(1L)).thenReturn(List.of());
        when(quizAttemptRepository.findAllWithQuizByUserIdOrderBySubmittedAtDesc(1L)).thenReturn(List.of());
        when(answerRepository.findIncorrectWithDetailsByUserId(1L)).thenReturn(List.of());
        when(studyActivityRepository.findByUserIdOrderByActivityDateDesc(1L)).thenReturn(List.of());
        when(preferenceRepository.findByUserId(1L)).thenReturn(Optional.empty());

        var summary = progressService.getProgressSummary(1L);

        assertEquals(0, summary.completedLessons());
        assertEquals(0, summary.overallPercentage());
        assertEquals(0, summary.currentStreakDays());
        assertEquals(0, summary.totalStudyMinutes());
        assertEquals(7, summary.weeklyActivity().size());
        assertTrue(summary.weeklyActivity().stream().allMatch(d -> d.minutesStudied() == 0));
        assertTrue(summary.recentAttempts().isEmpty());
        assertTrue(summary.recommendedReviews().isEmpty());
    }
}
