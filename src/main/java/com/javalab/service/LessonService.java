package com.javalab.service;

import com.javalab.domain.entity.Bookmark;
import com.javalab.domain.entity.Lesson;
import com.javalab.domain.entity.LessonProgress;
import com.javalab.domain.entity.Quiz;
import com.javalab.domain.entity.StudyActivity;
import com.javalab.domain.entity.Topic;
import com.javalab.domain.entity.User;
import com.javalab.domain.enums.BookmarkTargetType;
import com.javalab.domain.enums.LessonStatus;
import com.javalab.domain.enums.StudyActivityType;
import com.javalab.dto.response.ChoiceOptionDto;
import com.javalab.dto.response.KnowledgeCheckResultDto;
import com.javalab.dto.response.LessonCompletionDto;
import com.javalab.dto.response.LessonDetailDto;
import com.javalab.dto.response.LessonSectionDto;
import com.javalab.exception.ResourceNotFoundException;
import com.javalab.repository.BookmarkRepository;
import com.javalab.repository.LessonProgressRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.StudyActivityRepository;
import com.javalab.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class LessonService {

    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final QuizRepository quizRepository;
    private final BookmarkRepository bookmarkRepository;
    private final StudyActivityRepository studyActivityRepository;
    private final UserRepository userRepository;
    private final JsonContentHelper jsonContentHelper;
    private final ProgressService progressService;

    public LessonService(
            LessonRepository lessonRepository,
            LessonProgressRepository lessonProgressRepository,
            QuizRepository quizRepository,
            BookmarkRepository bookmarkRepository,
            StudyActivityRepository studyActivityRepository,
            UserRepository userRepository,
            JsonContentHelper jsonContentHelper,
            ProgressService progressService) {
        this.lessonRepository = lessonRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.quizRepository = quizRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.studyActivityRepository = studyActivityRepository;
        this.userRepository = userRepository;
        this.jsonContentHelper = jsonContentHelper;
        this.progressService = progressService;
    }

    @Transactional
    public LessonDetailDto openLesson(Long userId, Long lessonId) {
        Lesson lesson = lessonRepository.findWithTopicById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + lessonId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Instant now = Instant.now();
        LessonProgress progress = lessonProgressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> new LessonProgress(user, lesson));
        progress.setLastViewedAt(now);
        lessonProgressRepository.save(progress);

        return buildLessonDetailDto(userId, lesson, progress);
    }

    @Transactional(readOnly = true)
    public LessonDetailDto getLessonDetail(Long userId, Long lessonId) {
        Lesson lesson = lessonRepository.findWithTopicById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + lessonId));
        LessonProgress progress = lessonProgressRepository.findByUserIdAndLessonId(userId, lessonId).orElse(null);
        return buildLessonDetailDto(userId, lesson, progress);
    }

    @Transactional
    public LessonCompletionDto setLessonCompletion(Long userId, Long lessonId, boolean completed) {
        Lesson lesson = lessonRepository.findWithTopicById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + lessonId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Instant now = Instant.now();
        LessonProgress progress = lessonProgressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> new LessonProgress(user, lesson));
        progress.setLastViewedAt(now);
        if (completed) {
            progress.setStatus(LessonStatus.COMPLETED);
            if (progress.getCompletedAt() == null) {
                progress.setCompletedAt(now);
            }
            String refKey = "LESSON:" + lessonId;
            if (!studyActivityRepository.existsByUserIdAndActivityTypeAndReferenceKey(
                    userId, StudyActivityType.LESSON_COMPLETED, refKey)) {
                studyActivityRepository.save(new StudyActivity(
                        user,
                        LocalDate.now(),
                        StudyActivityType.LESSON_COMPLETED,
                        refKey,
                        lesson.getEstimatedMinutes()
                ));
            }
        } else {
            progress.setStatus(LessonStatus.IN_PROGRESS);
            progress.setCompletedAt(null);
        }
        lessonProgressRepository.save(progress);

        var summary = progressService.getProgressSummary(userId);
        return new LessonCompletionDto(
                lessonId,
                completed,
                summary.completedLessons(),
                summary.totalLessons(),
                summary.overallPercentage(),
                summary.currentStreakDays(),
                summary.todayMinutes()
        );
    }

    @Transactional
    public KnowledgeCheckResultDto checkKnowledgeCheck(Long userId, Long lessonId, String selectedAnswer) {
        Lesson lesson = lessonRepository.findWithTopicById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + lessonId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String normalized = selectedAnswer == null ? "" : selectedAnswer.trim();
        boolean correct = normalized.equalsIgnoreCase(lesson.getKnowledgeCheckAnswer());

        LessonProgress progress = lessonProgressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> new LessonProgress(user, lesson));
        progress.setLastViewedAt(Instant.now());
        if (correct) {
            progress.setKnowledgeCheckPassed(true);
        }
        lessonProgressRepository.save(progress);

        return new KnowledgeCheckResultDto(
                correct,
                normalized,
                lesson.getKnowledgeCheckAnswer(),
                lesson.getKnowledgeCheckExplanation(),
                progress.isKnowledgeCheckPassed()
        );
    }

    private LessonDetailDto buildLessonDetailDto(Long userId, Lesson lesson, LessonProgress progress) {
        Topic topic = lesson.getTopic();
        List<Lesson> roadmapLessons = lessonRepository.findAllWithTopicOrderByRoadmap();

        Long prevId = null;
        String prevTitle = null;
        Long nextId = null;
        String nextTitle = null;
        for (int i = 0; i < roadmapLessons.size(); i++) {
            if (roadmapLessons.get(i).getId().equals(lesson.getId())) {
                if (i > 0) {
                    prevId = roadmapLessons.get(i - 1).getId();
                    prevTitle = roadmapLessons.get(i - 1).getTitle();
                }
                if (i + 1 < roadmapLessons.size()) {
                    nextId = roadmapLessons.get(i + 1).getId();
                    nextTitle = roadmapLessons.get(i + 1).getTitle();
                }
                break;
            }
        }

        Quiz quiz = quizRepository.findByTopicId(topic.getId()).orElse(null);
        Long bookmarkId = bookmarkRepository
                .findByUserIdAndTargetKey(userId, BookmarkService.buildTargetKey(BookmarkTargetType.LESSON, lesson.getId()))
                .map(Bookmark::getId)
                .orElse(null);

        List<String> objectives = jsonContentHelper.splitObjectives(lesson.getLearningObjectives());
        List<LessonSectionDto> sections = jsonContentHelper.parseLessonSections(lesson.getContentSectionsJson());
        List<ChoiceOptionDto> kcOptions = jsonContentHelper.parseOptions(lesson.getKnowledgeCheckOptionsJson());

        return new LessonDetailDto(
                lesson.getId(),
                lesson.getSlug(),
                topic.getId(),
                topic.getSlug(),
                topic.getTitle(),
                topic.getModuleName(),
                topic.getDifficulty(),
                topic.getDifficulty().getLabel(),
                lesson.getTitle(),
                lesson.getSummary(),
                lesson.getEstimatedMinutes(),
                lesson.getSortOrder(),
                objectives,
                sections,
                lesson.getKnowledgeCheckPrompt(),
                lesson.getKnowledgeCheckCode(),
                kcOptions,
                progress != null && progress.isKnowledgeCheckPassed(),
                progress != null && progress.getStatus() == LessonStatus.COMPLETED,
                prevId,
                prevTitle,
                nextId,
                nextTitle,
                quiz == null ? null : quiz.getId(),
                quiz == null ? null : quiz.getTitle(),
                bookmarkId != null,
                bookmarkId
        );
    }
}
