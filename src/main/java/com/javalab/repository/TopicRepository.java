package com.javalab.repository;

import com.javalab.domain.entity.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    Optional<Topic> findBySlug(String slug);

    @Query("SELECT t FROM Topic t LEFT JOIN FETCH t.prerequisiteTopic ORDER BY t.moduleOrder ASC, t.sortOrder ASC")
    List<Topic> findAllWithPrerequisiteOrderByRoadmap();

    @Query("SELECT t FROM Topic t LEFT JOIN FETCH t.prerequisiteTopic WHERE t.id = :id")
    Optional<Topic> findWithPrerequisiteById(@Param("id") Long id);

    @Query("SELECT t FROM Topic t LEFT JOIN FETCH t.prerequisiteTopic WHERE t.slug = :slug")
    Optional<Topic> findWithPrerequisiteBySlug(@Param("slug") String slug);
}
