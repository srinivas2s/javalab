package com.javalab.service;

import com.javalab.domain.entity.Bookmark;
import com.javalab.domain.entity.Exercise;
import com.javalab.domain.entity.Quiz;
import com.javalab.domain.entity.QuizAttempt;
import com.javalab.domain.entity.QuizAttemptAnswer;
import com.javalab.domain.entity.StudyActivity;
import com.javalab.domain.entity.Topic;
import com.javalab.domain.entity.User;
import com.javalab.domain.enums.BookmarkTargetType;
import com.javalab.domain.enums.Difficulty;
import com.javalab.domain.enums.ExerciseType;
import com.javalab.domain.enums.StudyActivityType;
import com.javalab.dto.request.QuizSubmissionRequest;
import com.javalab.dto.response.ChoiceOptionDto;
import com.javalab.dto.response.ExerciseQuestionDto;
import com.javalab.dto.response.QuizAttemptDetailDto;
import com.javalab.dto.response.QuizAttemptSummaryDto;
import com.javalab.dto.response.QuizDetailDto;
import com.javalab.dto.response.QuizQuestionResultDto;
import com.javalab.dto.response.QuizSummaryDto;
import com.javalab.exception.BusinessValidationException;
import com.javalab.exception.ResourceNotFoundException;
import com.javalab.exception.UnauthorizedAccessException;
import com.javalab.repository.BookmarkRepository;
import com.javalab.repository.ExerciseRepository;
import com.javalab.repository.QuizAttemptAnswerRepository;
import com.javalab.repository.QuizAttemptRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.StudyActivityRepository;
import com.javalab.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class QuizService {

    private final QuizRepository quizRepository;
    private final ExerciseRepository exerciseRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final QuizAttemptAnswerRepository answerRepository;
    private final BookmarkRepository bookmarkRepository;
    private final StudyActivityRepository studyActivityRepository;
    private final UserRepository userRepository;
    private final JsonContentHelper jsonContentHelper;

    public QuizService(
            QuizRepository quizRepository,
            ExerciseRepository exerciseRepository,
            QuizAttemptRepository quizAttemptRepository,
            QuizAttemptAnswerRepository answerRepository,
            BookmarkRepository bookmarkRepository,
            StudyActivityRepository studyActivityRepository,
            UserRepository userRepository,
            JsonContentHelper jsonContentHelper) {
        this.quizRepository = quizRepository;
        this.exerciseRepository = exerciseRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.answerRepository = answerRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.studyActivityRepository = studyActivityRepository;
        this.userRepository = userRepository;
        this.jsonContentHelper = jsonContentHelper;
    }

    @Transactional(readOnly = true)
    public List<QuizSummaryDto> listQuizzes(Long userId, Difficulty difficulty, String status) {
        List<Quiz> quizzes = quizRepository.findAllWithTopicOrderByRoadmap();
        List<QuizAttempt> attempts = quizAttemptRepository.findAllWithQuizByUserIdOrderBySubmittedAtDesc(userId);

        Map<Long, List<QuizAttempt>> attemptsByQuiz = new HashMap<>();
        for (QuizAttempt attempt : attempts) {
            attemptsByQuiz.computeIfAbsent(attempt.getQuiz().getId(), k -> new ArrayList<>()).add(attempt);
        }

        String normalizedStatus = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        List<QuizSummaryDto> list = new ArrayList<>();
        for (Quiz quiz : quizzes) {
            if (difficulty != null && quiz.getDifficulty() != difficulty) {
                continue;
            }
            List<QuizAttempt> quizAttempts = attemptsByQuiz.getOrDefault(quiz.getId(), List.of());
            QuizSummaryDto summary = toQuizSummary(quiz, quizAttempts);

            if ("PASSED".equals(normalizedStatus) && (summary.bestPercentage() == null || summary.bestPercentage() < quiz.getPassPercentage())) {
                continue;
            }
            if ("UNATTEMPTED".equals(normalizedStatus) && summary.attemptCount() > 0) {
                continue;
            }
            if ("NEEDS_REVIEW".equals(normalizedStatus)
                    && (summary.attemptCount() == 0 || (summary.bestPercentage() != null && summary.bestPercentage() >= quiz.getPassPercentage()))) {
                continue;
            }
            list.add(summary);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public QuizDetailDto getQuizDetail(Long userId, Long quizId) {
        Quiz quiz = quizRepository.findWithTopicById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found: " + quizId));
        List<Exercise> exercises = exerciseRepository.findByQuizIdOrderBySortOrderAsc(quizId);
        List<QuizAttempt> attempts = quizAttemptRepository.findByUserIdAndQuizIdOrderBySubmittedAtDesc(userId, quizId);
        Map<Long, Long> exerciseBookmarks = loadExerciseBookmarks(userId);

        List<ExerciseQuestionDto> questionDtos = exercises.stream()
                .map(ex -> {
                    Long bookmarkId = exerciseBookmarks.get(ex.getId());
                    return new ExerciseQuestionDto(
                            ex.getId(),
                            ex.getSortOrder(),
                            ex.getExerciseType(),
                            ex.getExerciseType().getLabel(),
                            ex.getPrompt(),
                            ex.getCodeSnippet(),
                            jsonContentHelper.parseOptions(ex.getOptionsJson()),
                            ex.getAnswerHint(),
                            bookmarkId != null,
                            bookmarkId
                    );
                })
                .toList();

        List<QuizAttemptSummaryDto> recentAttempts = attempts.stream()
                .limit(10)
                .map(this::toAttemptSummary)
                .toList();

        return new QuizDetailDto(toQuizSummary(quiz, attempts), questionDtos, recentAttempts);
    }

    @Transactional
    public QuizAttemptDetailDto submitQuizAttempt(Long userId, Long quizId, QuizSubmissionRequest request) {
        Quiz quiz = quizRepository.findWithTopicById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found: " + quizId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<Exercise> exercises = exerciseRepository.findByQuizIdOrderBySortOrderAsc(quizId);
        if (exercises.isEmpty()) {
            throw new BusinessValidationException("This quiz has no questions available yet.");
        }

        Map<Long, String> submitted = request.answers();
        for (Exercise exercise : exercises) {
            String value = submitted.get(exercise.getId());
            if (value == null || value.isBlank()) {
                throw new BusinessValidationException("Please answer every question before submitting the quiz.");
            }
        }

        int score = 0;
        List<QuizAttemptAnswer> answerEntities = new ArrayList<>();
        int durationSeconds = request.durationSeconds() == null ? 60 : Math.max(0, request.durationSeconds());

        QuizAttempt attempt = new QuizAttempt();
        attempt.setUser(user);
        attempt.setQuiz(quiz);
        attempt.setTotalQuestions(exercises.size());
        attempt.setDurationSeconds(durationSeconds);
        attempt.setSubmittedAt(Instant.now());

        for (Exercise exercise : exercises) {
            String rawAnswer = submitted.get(exercise.getId()).trim();
            boolean correct = evaluateAnswer(exercise, rawAnswer);
            if (correct) {
                score++;
            }
            answerEntities.add(new QuizAttemptAnswer(attempt, exercise, rawAnswer, correct));
        }

        int percentage = (int) Math.round((score * 100.0) / exercises.size());
        boolean passed = percentage >= quiz.getPassPercentage();
        attempt.setScore(score);
        attempt.setPercentage(percentage);
        attempt.setPassed(passed);

        QuizAttempt savedAttempt = quizAttemptRepository.save(attempt);
        answerRepository.saveAll(answerEntities);

        int cappedMinutes = Math.min(
                Math.max(quiz.getEstimatedMinutes() * 2, 20),
                Math.max(2, (int) Math.ceil(Math.max(60, durationSeconds) / 60.0))
        );
        studyActivityRepository.save(new StudyActivity(
                user,
                LocalDate.now(),
                StudyActivityType.QUIZ_ATTEMPTED,
                "ATTEMPT:" + savedAttempt.getId(),
                cappedMinutes
        ));

        return buildAttemptDetail(savedAttempt, answerEntities, loadExerciseBookmarks(userId));
    }

    @Transactional(readOnly = true)
    public QuizAttemptDetailDto getAttemptDetail(Long userId, Long attemptId) {
        QuizAttempt attempt = quizAttemptRepository.findDetailedById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz attempt not found: " + attemptId));
        if (!attempt.getUser().getId().equals(userId)) {
            throw new UnauthorizedAccessException("You cannot view another learner's quiz attempt.");
        }
        List<QuizAttemptAnswer> answers = answerRepository.findWithExerciseByAttemptId(attemptId);
        return buildAttemptDetail(attempt, answers, loadExerciseBookmarks(userId));
    }

    public boolean evaluateAnswer(Exercise exercise, String rawSubmitted) {
        if (rawSubmitted == null || rawSubmitted.isBlank()) {
            return false;
        }
        String trimmed = rawSubmitted.trim();
        if (exercise.getExerciseType().isChoiceBased()) {
            if (trimmed.equalsIgnoreCase(exercise.getCorrectAnswer())) {
                return true;
            }
            List<ChoiceOptionDto> options = jsonContentHelper.parseOptions(exercise.getOptionsJson());
            return options.stream()
                    .anyMatch(opt -> opt.text().equalsIgnoreCase(trimmed)
                            && opt.key().equalsIgnoreCase(exercise.getCorrectAnswer()));
        }
        if (exercise.getExerciseType() == ExerciseType.PREDICT_OUTPUT) {
            String normalizedSubmitted = normalizeMultilineOutput(trimmed);
            if (normalizedSubmitted.equals(normalizeMultilineOutput(exercise.getCorrectAnswer()))) {
                return true;
            }
            return jsonContentHelper.parseStringList(exercise.getAcceptedAnswersJson()).stream()
                    .anyMatch(alt -> normalizedSubmitted.equals(normalizeMultilineOutput(alt)));
        }
        String normalizedShort = normalizeShortAnswer(trimmed);
        if (normalizedShort.equalsIgnoreCase(normalizeShortAnswer(exercise.getCorrectAnswer()))) {
            return true;
        }
        return jsonContentHelper.parseStringList(exercise.getAcceptedAnswersJson()).stream()
                .anyMatch(alt -> normalizedShort.equalsIgnoreCase(normalizeShortAnswer(alt)));
    }

    private String normalizeMultilineOutput(String raw) {
        return raw.replace("\r\n", "\n")
                .trim()
                .lines()
                .map(String::stripTrailing)
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");
    }

    private String normalizeShortAnswer(String raw) {
        return raw.trim().replaceAll("\\s+", " ");
    }

    private QuizAttemptDetailDto buildAttemptDetail(
            QuizAttempt attempt,
            List<QuizAttemptAnswer> answers,
            Map<Long, Long> exerciseBookmarks) {

        Quiz quiz = attempt.getQuiz();
        Topic topic = quiz.getTopic();
        List<QuizQuestionResultDto> results = answers.stream()
                .map(answer -> {
                    Exercise ex = answer.getExercise();
                    List<ChoiceOptionDto> options = jsonContentHelper.parseOptions(ex.getOptionsJson());
                    Long bookmarkId = exerciseBookmarks.get(ex.getId());
                    return new QuizQuestionResultDto(
                            ex.getId(),
                            ex.getSortOrder(),
                            ex.getExerciseType(),
                            ex.getExerciseType().getLabel(),
                            ex.getPrompt(),
                            ex.getCodeSnippet(),
                            options,
                            formatChoiceDisplay(options, answer.getSubmittedAnswer()),
                            formatChoiceDisplay(options, ex.getCorrectAnswer()),
                            answer.isCorrect(),
                            ex.getExplanation(),
                            bookmarkId != null,
                            bookmarkId
                    );
                })
                .toList();

        return new QuizAttemptDetailDto(
                attempt.getId(),
                quiz.getId(),
                quiz.getTitle(),
                topic.getId(),
                topic.getSlug(),
                topic.getTitle(),
                attempt.getScore(),
                attempt.getTotalQuestions(),
                attempt.getPercentage(),
                attempt.isPassed(),
                quiz.getPassPercentage(),
                attempt.getDurationSeconds(),
                attempt.getSubmittedAt(),
                results
        );
    }

    private String formatChoiceDisplay(List<ChoiceOptionDto> options, String keyOrText) {
        if (options == null || options.isEmpty()) {
            return keyOrText;
        }
        return options.stream()
                .filter(opt -> opt.key().equalsIgnoreCase(keyOrText))
                .findFirst()
                .map(opt -> opt.key() + ". " + opt.text())
                .orElse(keyOrText);
    }

    private Map<Long, Long> loadExerciseBookmarks(Long userId) {
        Map<Long, Long> map = new HashMap<>();
        for (Bookmark b : bookmarkRepository.findAllDetailedByUserId(userId)) {
            if (b.getTargetType() == BookmarkTargetType.EXERCISE && b.getExercise() != null) {
                map.put(b.getExercise().getId(), b.getId());
            }
        }
        return map;
    }

    private QuizSummaryDto toQuizSummary(Quiz quiz, List<QuizAttempt> attempts) {
        Topic topic = quiz.getTopic();
        int qCount = (int) exerciseRepository.countByQuizId(quiz.getId());
        Integer best = attempts.stream().map(QuizAttempt::getPercentage).max(Integer::compareTo).orElse(null);
        boolean latestPassed = !attempts.isEmpty() && attempts.get(0).isPassed();
        return new QuizSummaryDto(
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
                best,
                latestPassed
        );
    }

    private QuizAttemptSummaryDto toAttemptSummary(QuizAttempt attempt) {
        Quiz quiz = attempt.getQuiz();
        Topic topic = quiz.getTopic();
        return new QuizAttemptSummaryDto(
                attempt.getId(),
                quiz.getId(),
                quiz.getTitle(),
                topic.getId(),
                topic.getTitle(),
                attempt.getScore(),
                attempt.getTotalQuestions(),
                attempt.getPercentage(),
                attempt.isPassed(),
                attempt.getDurationSeconds(),
                attempt.getSubmittedAt()
        );
    }
}
