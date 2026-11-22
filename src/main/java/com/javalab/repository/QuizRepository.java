package com.javalab.repository;

import com.javalab.domain.entity.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    Optional<Quiz> findBySlug(String slug);

    Optional<Quiz> findByTopicId(Long topicId);

    @Query("SELECT q FROM Quiz q JOIN FETCH q.topic t WHERE q.id = :id")
    Optional<Quiz> findWithTopicById(@Param("id") Long id);

    @Query("SELECT q FROM Quiz q JOIN FETCH q.topic t ORDER BY t.moduleOrder ASC, t.sortOrder ASC")
    List<Quiz> findAllWithTopicOrderByRoadmap();
}
