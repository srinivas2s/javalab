package com.javalab.service;

import com.javalab.domain.enums.ExerciseType;
import com.javalab.repository.ExerciseRepository;
import com.javalab.repository.LessonProgressRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizAttemptRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.TopicRepository;
import com.javalab.repository.UserRepository;
import com.javalab.service.seed.CurriculumSeedService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CurriculumSeedAndFlywayIntegrationTest {

    @Autowired private CurriculumSeedService curriculumSeedService;
    @Autowired private TopicRepository topicRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private ExerciseRepository exerciseRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private LessonProgressRepository lessonProgressRepository;
    @Autowired private QuizAttemptRepository quizAttemptRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void seedsCompleteCurriculumIdempotentlyWithoutFakeLearnerActivity() {
        long topicsCount = topicRepository.count();
        long lessonsCount = lessonRepository.count();
        long quizzesCount = quizRepository.count();
        long exercisesCount = exerciseRepository.count();

        assertEquals(18, topicsCount);
        assertTrue(lessonsCount >= 22);
        assertEquals(18, quizzesCount);
        assertTrue(exercisesCount >= 60);

        Set<ExerciseType> seededTypes = exerciseRepository.findAll().stream()
                .map(e -> e.getExerciseType())
                .collect(Collectors.toSet());
        assertEquals(EnumSet.allOf(ExerciseType.class), seededTypes);

        // Repeatable execution must not duplicate rows
        curriculumSeedService.run(new DefaultApplicationArguments());

        assertEquals(topicsCount, topicRepository.count());
        assertEquals(lessonsCount, lessonRepository.count());
        assertEquals(quizzesCount, quizRepository.count());
        assertEquals(exercisesCount, exerciseRepository.count());

        // No fake learner accounts or fake activity seeded
        assertEquals(0, userRepository.count());
        assertEquals(0, lessonProgressRepository.count());
        assertEquals(0, quizAttemptRepository.count());

        // Flyway V2 Spring Session JDBC tables exist and are queryable
        Integer sessionCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM spring_session", Integer.class);
        assertNotNull(sessionCount);
        assertTrue(sessionCount >= 0);
    }
}
