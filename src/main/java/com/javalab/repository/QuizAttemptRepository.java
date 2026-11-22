package com.javalab.repository;

import com.javalab.domain.entity.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    @Query("SELECT qa FROM QuizAttempt qa JOIN FETCH qa.quiz q JOIN FETCH q.topic WHERE qa.user.id = :userId ORDER BY qa.submittedAt DESC")
    List<QuizAttempt> findAllWithQuizByUserIdOrderBySubmittedAtDesc(@Param("userId") Long userId);

    @Query("SELECT qa FROM QuizAttempt qa JOIN FETCH qa.quiz q JOIN FETCH q.topic WHERE qa.user.id = :userId AND q.id = :quizId ORDER BY qa.submittedAt DESC")
    List<QuizAttempt> findByUserIdAndQuizIdOrderBySubmittedAtDesc(@Param("userId") Long userId, @Param("quizId") Long quizId);

    @Query("SELECT qa FROM QuizAttempt qa JOIN FETCH qa.user JOIN FETCH qa.quiz q JOIN FETCH q.topic WHERE qa.id = :id")
    Optional<QuizAttempt> findDetailedById(@Param("id") Long id);
}
