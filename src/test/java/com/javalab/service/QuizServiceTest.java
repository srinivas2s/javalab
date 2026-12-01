package com.javalab.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.javalab.domain.entity.Exercise;
import com.javalab.domain.entity.Quiz;
import com.javalab.domain.entity.QuizAttempt;
import com.javalab.domain.entity.Topic;
import com.javalab.domain.entity.User;
import com.javalab.domain.enums.Difficulty;
import com.javalab.domain.enums.ExerciseType;
import com.javalab.dto.request.QuizSubmissionRequest;
import com.javalab.dto.response.QuizAttemptDetailDto;
import com.javalab.exception.BusinessValidationException;
import com.javalab.exception.UnauthorizedAccessException;
import com.javalab.repository.BookmarkRepository;
import com.javalab.repository.ExerciseRepository;
import com.javalab.repository.QuizAttemptAnswerRepository;
import com.javalab.repository.QuizAttemptRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.StudyActivityRepository;
import com.javalab.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock private QuizRepository quizRepository;
    @Mock private ExerciseRepository exerciseRepository;
    @Mock private QuizAttemptRepository quizAttemptRepository;
    @Mock private QuizAttemptAnswerRepository answerRepository;
    @Mock private BookmarkRepository bookmarkRepository;
    @Mock private StudyActivityRepository studyActivityRepository;
    @Mock private UserRepository userRepository;

    private QuizService quizService;
    private JsonContentHelper jsonHelper;

    @BeforeEach
    void setUp() {
        jsonHelper = new JsonContentHelper(new ObjectMapper());
        quizService = new QuizService(
                quizRepository,
                exerciseRepository,
                quizAttemptRepository,
                answerRepository,
                bookmarkRepository,
                studyActivityRepository,
                userRepository,
                jsonHelper
        );
    }

    @Test
    void evaluateAnswerHandlesAllFourExerciseTypes() {
        Exercise mc = new Exercise();
        mc.setExerciseType(ExerciseType.MULTIPLE_CHOICE);
        mc.setOptionsJson("[{\"key\":\"A\",\"text\":\"First\"},{\"key\":\"B\",\"text\":\"Second\"}]");
        mc.setCorrectAnswer("B");
        assertTrue(quizService.evaluateAnswer(mc, "b"));
        assertTrue(quizService.evaluateAnswer(mc, "Second"));
        assertFalse(quizService.evaluateAnswer(mc, "A"));

        Exercise findError = new Exercise();
        findError.setExerciseType(ExerciseType.FIND_ERROR);
        findError.setOptionsJson("[{\"key\":\"A\",\"text\":\"Missing semicolon\"},{\"key\":\"B\",\"text\":\"Wrong type\"}]");
        findError.setCorrectAnswer("A");
        assertTrue(quizService.evaluateAnswer(findError, "A"));
        assertFalse(quizService.evaluateAnswer(findError, "B"));

        Exercise predict = new Exercise();
        predict.setExerciseType(ExerciseType.PREDICT_OUTPUT);
        predict.setCorrectAnswer("Step 1\nReady");
        assertTrue(quizService.evaluateAnswer(predict, "Step 1\r\nReady  "));
        assertFalse(quizService.evaluateAnswer(predict, "Step 2\nReady"));

        Exercise shortAns = new Exercise();
        shortAns.setExerciseType(ExerciseType.SHORT_ANSWER);
        shortAns.setCorrectAnswer("final");
        shortAns.setAcceptedAnswersJson("[\"final keyword\"]");
        assertTrue(quizService.evaluateAnswer(shortAns, "  FINAL  "));
        assertTrue(quizService.evaluateAnswer(shortAns, "final   keyword"));
        assertFalse(quizService.evaluateAnswer(shortAns, "static"));
    }

    @Test
    void submitQuizAttemptGradesAndLogsStudyActivity() {
        User user = new User("learner@javalab.dev", "hash", "Learner");
        ReflectionTestUtils.setField(user, "id", 10L);

        Topic topic = new Topic();
        ReflectionTestUtils.setField(topic, "id", 1L);
        topic.setSlug("loops");
        topic.setTitle("Loops");

        Quiz quiz = new Quiz();
        ReflectionTestUtils.setField(quiz, "id", 5L);
        quiz.setTopic(topic);
        quiz.setTitle("Loops Quiz");
        quiz.setPassPercentage(70);
        quiz.setEstimatedMinutes(5);
        quiz.setDifficulty(Difficulty.BEGINNER);

        Exercise q1 = new Exercise();
        ReflectionTestUtils.setField(q1, "id", 101L);
        q1.setSortOrder(1);
        q1.setExerciseType(ExerciseType.MULTIPLE_CHOICE);
        q1.setPrompt("Q1");
        q1.setOptionsJson("[{\"key\":\"A\",\"text\":\"Yes\"},{\"key\":\"B\",\"text\":\"No\"}]");
        q1.setCorrectAnswer("A");
        q1.setExplanation("A is right");

        Exercise q2 = new Exercise();
        ReflectionTestUtils.setField(q2, "id", 102L);
        q2.setSortOrder(2);
        q2.setExerciseType(ExerciseType.SHORT_ANSWER);
        q2.setPrompt("Q2");
        q2.setCorrectAnswer("break");
        q2.setExplanation("break exits loop");

        when(quizRepository.findWithTopicById(5L)).thenReturn(Optional.of(quiz));
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(exerciseRepository.findByQuizIdOrderBySortOrderAsc(5L)).thenReturn(List.of(q1, q2));
        when(quizAttemptRepository.save(any(QuizAttempt.class))).thenAnswer(inv -> {
            QuizAttempt a = inv.getArgument(0);
            ReflectionTestUtils.setField(a, "id", 77L);
            return a;
        });
        when(bookmarkRepository.findAllDetailedByUserId(10L)).thenReturn(List.of());

        QuizSubmissionRequest req = new QuizSubmissionRequest(Map.of(101L, "A", 102L, "continue"), 120);
        QuizAttemptDetailDto result = quizService.submitQuizAttempt(10L, 5L, req);

        assertEquals(77L, result.id());
        assertEquals(1, result.score());
        assertEquals(2, result.totalQuestions());
        assertEquals(50, result.percentage());
        assertFalse(result.passed());
        assertTrue(result.results().get(0).correct());
        assertFalse(result.results().get(1).correct());
        verify(answerRepository).saveAll(anyList());
        verify(studyActivityRepository).save(any());
    }

    @Test
    void submitQuizAttemptRejectsMissingAnswers() {
        Quiz quiz = new Quiz();
        ReflectionTestUtils.setField(quiz, "id", 5L);
        Exercise q1 = new Exercise();
        ReflectionTestUtils.setField(q1, "id", 101L);

        when(quizRepository.findWithTopicById(5L)).thenReturn(Optional.of(quiz));
        when(userRepository.findById(10L)).thenReturn(Optional.of(new User("a@b.com", "h", "A")));
        when(exerciseRepository.findByQuizIdOrderBySortOrderAsc(5L)).thenReturn(List.of(q1));

        assertThrows(BusinessValidationException.class,
                () -> quizService.submitQuizAttempt(10L, 5L, new QuizSubmissionRequest(Map.of(999L, "A"), 30)));
    }

    @Test
    void getAttemptDetailBlocksOtherLearners() {
        User owner = new User("owner@javalab.dev", "h", "Owner");
        ReflectionTestUtils.setField(owner, "id", 10L);

        QuizAttempt attempt = new QuizAttempt();
        ReflectionTestUtils.setField(attempt, "id", 55L);
        attempt.setUser(owner);

        when(quizAttemptRepository.findDetailedById(55L)).thenReturn(Optional.of(attempt));

        assertThrows(UnauthorizedAccessException.class, () -> quizService.getAttemptDetail(99L, 55L));
    }
}
