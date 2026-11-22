package com.javalab.repository;

import com.javalab.domain.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    Optional<LessonProgress> findByUserIdAndLessonId(Long userId, Long lessonId);

    @Query("SELECT lp FROM LessonProgress lp JOIN FETCH lp.lesson l JOIN FETCH l.topic t WHERE lp.user.id = :userId ORDER BY lp.lastViewedAt DESC")
    List<LessonProgress> findAllWithLessonByUserIdOrderByLastViewedDesc(@Param("userId") Long userId);
}
