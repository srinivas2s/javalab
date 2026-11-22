package com.javalab.repository;

import com.javalab.domain.entity.QuizAttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuizAttemptAnswerRepository extends JpaRepository<QuizAttemptAnswer, Long> {

    @Query("SELECT a FROM QuizAttemptAnswer a JOIN FETCH a.exercise e WHERE a.attempt.id = :attemptId ORDER BY e.sortOrder ASC")
    List<QuizAttemptAnswer> findWithExerciseByAttemptId(@Param("attemptId") Long attemptId);

    @Query("""
            SELECT a FROM QuizAttemptAnswer a
            JOIN FETCH a.attempt att
            JOIN FETCH att.quiz q
            JOIN FETCH q.topic t
            JOIN FETCH a.exercise e
            WHERE att.user.id = :userId AND a.correct = false
            ORDER BY att.submittedAt DESC
            """)
    List<QuizAttemptAnswer> findIncorrectWithDetailsByUserId(@Param("userId") Long userId);
}
