package com.javalab.repository;

import com.javalab.domain.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    Optional<Lesson> findBySlug(String slug);

    List<Lesson> findByTopicIdOrderBySortOrderAsc(Long topicId);

    @Query("SELECT l FROM Lesson l JOIN FETCH l.topic t WHERE l.id = :id")
    Optional<Lesson> findWithTopicById(@Param("id") Long id);

    @Query("SELECT l FROM Lesson l JOIN FETCH l.topic t WHERE l.slug = :slug")
    Optional<Lesson> findWithTopicBySlug(@Param("slug") String slug);

    @Query("SELECT l FROM Lesson l JOIN FETCH l.topic t ORDER BY t.moduleOrder ASC, t.sortOrder ASC, l.sortOrder ASC")
    List<Lesson> findAllWithTopicOrderByRoadmap();
}
