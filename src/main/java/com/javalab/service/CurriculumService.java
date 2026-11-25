package com.javalab.service;

import com.javalab.domain.entity.Bookmark;
import com.javalab.domain.entity.Lesson;
import com.javalab.domain.entity.LessonProgress;
import com.javalab.domain.entity.Quiz;
import com.javalab.domain.entity.QuizAttempt;
import com.javalab.domain.entity.Topic;
import com.javalab.domain.enums.BookmarkTargetType;
import com.javalab.domain.enums.Difficulty;
import com.javalab.domain.enums.LessonStatus;
import com.javalab.dto.response.LessonSummaryDto;
import com.javalab.dto.response.QuizSummaryDto;
import com.javalab.dto.response.TopicDetailDto;
import com.javalab.dto.response.TopicSummaryDto;
import com.javalab.exception.ResourceNotFoundException;
import com.javalab.repository.BookmarkRepository;
import com.javalab.repository.ExerciseRepository;
import com.javalab.repository.LessonProgressRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizAttemptRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CurriculumService {

    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final QuizRepository quizRepository;
    private final ExerciseRepository exerciseRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final BookmarkRepository bookmarkRepository;

    public CurriculumService(
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            QuizRepository quizRepository,
            ExerciseRepository exerciseRepository,
            LessonProgressRepository lessonProgressRepository,
            QuizAttemptRepository quizAttemptRepository,
            BookmarkRepository bookmarkRepository) {
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.quizRepository = quizRepository;
        this.exerciseRepository = exerciseRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.bookmarkRepository = bookmarkRepository;
    }

    @Transactional(readOnly = true)
    public List<TopicSummaryDto> listTopics(
            Long userId,
            String search,
            Difficulty difficulty,
            String statusFilter,
            Boolean bookmarkedOnly) {

        List<Topic> topics = topicRepository.findAllWithPrerequisiteOrderByRoadmap();
        List<Lesson> lessons = lessonRepository.findAllWithTopicOrderByRoadmap();
        List<Quiz> quizzes = quizRepository.findAllWithTopicOrderByRoadmap();
        List<LessonProgress> progresses = lessonProgressRepository.findAllWithLessonByUserIdOrderByLastViewedDesc(userId);
        List<QuizAttempt> attempts = quizAttemptRepository.findAllWithQuizByUserIdOrderBySubmittedAtDesc(userId);
        List<Bookmark> bookmarks = bookmarkRepository.findAllDetailedByUserId(userId);

        Map<Long, List<Lesson>> lessonsByTopic = new HashMap<>();
        for (Lesson lesson : lessons) {
            lessonsByTopic.computeIfAbsent(lesson.getTopic().getId(), k -> new ArrayList<>()).add(lesson);
        }

        Map<Long, Quiz> quizByTopic = new HashMap<>();
        for (Quiz quiz : quizzes) {
            quizByTopic.putIfAbsent(quiz.getTopic().getId(), quiz);
        }

        Map<Long, LessonProgress> progressByLesson = new HashMap<>();
        for (LessonProgress lp : progresses) {
            progressByLesson.put(lp.getLesson().getId(), lp);
        }

        Map<Long, Integer> bestScoreByQuiz = new HashMap<>();
        for (QuizAttempt attempt : attempts) {
            Long qId = attempt.getQuiz().getId();
            bestScoreByQuiz.merge(qId, attempt.getPercentage(), Math::max);
        }

        Map<Long, Long> topicBookmarks = new HashMap<>();
        for (Bookmark b : bookmarks) {
            if (b.getTargetType() == BookmarkTargetType.TOPIC && b.getTopic() != null) {
                topicBookmarks.put(b.getTopic().getId(), b.getId());
            }
        }

        String normalizedQuery = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String normalizedStatus = statusFilter == null ? "" : statusFilter.trim().toUpperCase(Locale.ROOT);

        List<TopicSummaryDto> summaries = new ArrayList<>();
        for (Topic topic : topics) {
            List<Lesson> topicLessons = lessonsByTopic.getOrDefault(topic.getId(), List.of());
            int completedCount = 0;
            boolean anyStarted = false;
            for (Lesson lesson : topicLessons) {
                LessonProgress lp = progressByLesson.get(lesson.getId());
                if (lp != null) {
                    anyStarted = true;
                    if (lp.getStatus() == LessonStatus.COMPLETED) {
                        completedCount++;
                    }
                }
            }

            String status;
            if (!topicLessons.isEmpty() && completedCount == topicLessons.size()) {
                status = "COMPLETED";
            } else if (anyStarted || completedCount > 0) {
                status = "IN_PROGRESS";
            } else {
                status = "NOT_STARTED";
            }

            Long firstLessonId = topicLessons.isEmpty() ? null : topicLessons.get(0).getId();
            Quiz quiz = quizByTopic.get(topic.getId());
            Long quizId = quiz == null ? null : quiz.getId();
            Integer bestQuiz = quizId == null ? null : bestScoreByQuiz.get(quizId);
            Long bookmarkId = topicBookmarks.get(topic.getId());

            TopicSummaryDto dto = new TopicSummaryDto(
                    topic.getId(),
                    topic.getSlug(),
                    topic.getTitle(),
                    topic.getModuleName(),
                    topic.getModuleOrder(),
                    topic.getSortOrder(),
                    topic.getDescription(),
                    topic.getDifficulty(),
                    topic.getDifficulty().getLabel(),
                    topic.getEstimatedMinutes(),
                    topic.getPrerequisiteTopic() == null ? null : topic.getPrerequisiteTopic().getId(),
                    topic.getPrerequisiteTopic() == null ? null : topic.getPrerequisiteTopic().getTitle(),
                    topic.getPrerequisiteTopic() == null ? null : topic.getPrerequisiteTopic().getSlug(),
                    topic.getAccentColor(),
                    topicLessons.size(),
                    completedCount,
                    status,
                    firstLessonId,
                    quizId,
                    bestQuiz,
                    bookmarkId != null,
                    bookmarkId
            );

            if (!matchesSearch(dto, normalizedQuery)) {
                continue;
            }
            if (difficulty != null && dto.difficulty() != difficulty) {
                continue;
            }
            if (!normalizedStatus.isBlank() && !"ALL".equals(normalizedStatus) && !dto.status().equals(normalizedStatus)) {
                continue;
            }
            if (Boolean.TRUE.equals(bookmarkedOnly) && !dto.bookmarked()) {
                continue;
            }
            summaries.add(dto);
        }

        return summaries;
    }

    @Transactional(readOnly = true)
    public TopicDetailDto getTopicDetail(Long userId, Long topicId) {
        Topic topic = topicRepository.findWithPrerequisiteById(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found: " + topicId));
        return buildTopicDetail(userId, topic);
    }

    @Transactional(readOnly = true)
    public TopicDetailDto getTopicDetailBySlug(Long userId, String slug) {
        Topic topic = topicRepository.findWithPrerequisiteBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found: " + slug));
        return buildTopicDetail(userId, topic);
    }

    private TopicDetailDto buildTopicDetail(Long userId, Topic topic) {
        List<Lesson> lessons = lessonRepository.findByTopicIdOrderBySortOrderAsc(topic.getId());
        Map<Long, LessonProgress> progressMap = new HashMap<>();
        for (LessonProgress lp : lessonProgressRepository.findAllWithLessonByUserIdOrderByLastViewedDesc(userId)) {
            progressMap.put(lp.getLesson().getId(), lp);
        }

        int completedCount = 0;
        boolean anyStarted = false;
        List<LessonSummaryDto> lessonDtos = new ArrayList<>();
        for (Lesson lesson : lessons) {
            LessonProgress lp = progressMap.get(lesson.getId());
            boolean completed = lp != null && lp.getStatus() == LessonStatus.COMPLETED;
            boolean inProgress = lp != null && lp.getStatus() == LessonStatus.IN_PROGRESS;
            if (completed) {
                completedCount++;
            }
            if (lp != null) {
                anyStarted = true;
            }
            lessonDtos.add(new LessonSummaryDto(
                    lesson.getId(),
                    lesson.getSlug(),
                    lesson.getTitle(),
                    lesson.getSortOrder(),
                    lesson.getEstimatedMinutes(),
                    lesson.getSummary(),
                    completed,
                    inProgress,
                    lp == null ? null : lp.getLastViewedAt()
            ));
        }

        String status = (!lessons.isEmpty() && completedCount == lessons.size())
                ? "COMPLETED"
                : (anyStarted ? "IN_PROGRESS" : "NOT_STARTED");

        Quiz quiz = quizRepository.findByTopicId(topic.getId()).orElse(null);
        QuizSummaryDto quizDto = null;
        Integer bestQuiz = null;
        if (quiz != null) {
            List<QuizAttempt> attempts = quizAttemptRepository.findByUserIdAndQuizIdOrderBySubmittedAtDesc(userId, quiz.getId());
            bestQuiz = attempts.stream().map(QuizAttempt::getPercentage).max(Integer::compareTo).orElse(null);
            boolean latestPassed = !attempts.isEmpty() && attempts.get(0).isPassed();
            int qCount = (int) exerciseRepository.countByQuizId(quiz.getId());
            quizDto = new QuizSummaryDto(
                    quiz.getId(),
                    quiz.getSlug(),
                    topic.getId(),
                    topic.getSlug(),
                    topic.getTitle(),
                    quiz.getDifficulty(),
                    quiz.getDifficulty().getLabel(),
                    quiz.getTitle(),
                    quiz.getDescription(),
                    quiz.getPassPercentage(),
                    quiz.getEstimatedMinutes(),
                    qCount,
                    attempts.size(),
                    bestQuiz,
                    latestPassed
            );
        }

        Long bookmarkId = bookmarkRepository
                .findByUserIdAndTargetKey(userId, BookmarkService.buildTargetKey(BookmarkTargetType.TOPIC, topic.getId()))
                .map(Bookmark::getId)
                .orElse(null);

        TopicSummaryDto topicDto = new TopicSummaryDto(
                topic.getId(),
                topic.getSlug(),
                topic.getTitle(),
                topic.getModuleName(),
                topic.getModuleOrder(),
                topic.getSortOrder(),
                topic.getDescription(),
                topic.getDifficulty(),
                topic.getDifficulty().getLabel(),
                topic.getEstimatedMinutes(),
                topic.getPrerequisiteTopic() == null ? null : topic.getPrerequisiteTopic().getId(),
                topic.getPrerequisiteTopic() == null ? null : topic.getPrerequisiteTopic().getTitle(),
                topic.getPrerequisiteTopic() == null ? null : topic.getPrerequisiteTopic().getSlug(),
                topic.getAccentColor(),
                lessons.size(),
                completedCount,
                status,
                lessons.isEmpty() ? null : lessons.get(0).getId(),
                quiz == null ? null : quiz.getId(),
                bestQuiz,
                bookmarkId != null,
                bookmarkId
        );

        return new TopicDetailDto(topicDto, lessonDtos, quizDto);
    }

    private boolean matchesSearch(TopicSummaryDto dto, String query) {
        if (query.isEmpty()) {
            return true;
        }
        return dto.title().toLowerCase(Locale.ROOT).contains(query)
                || dto.description().toLowerCase(Locale.ROOT).contains(query)
                || dto.moduleName().toLowerCase(Locale.ROOT).contains(query);
    }
}
