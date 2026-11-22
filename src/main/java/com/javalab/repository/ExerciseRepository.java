package com.javalab.repository;

import com.javalab.domain.entity.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    List<Exercise> findByQuizIdOrderBySortOrderAsc(Long quizId);

    @Query("SELECT e FROM Exercise e JOIN FETCH e.quiz q JOIN FETCH q.topic WHERE e.id = :id")
    Optional<Exercise> findWithQuizAndTopicById(@Param("id") Long id);

    long countByQuizId(Long quizId);
}
