package com.javalab.repository;

import com.javalab.domain.entity.Bookmark;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    @Query("""
            SELECT b FROM Bookmark b
            LEFT JOIN FETCH b.topic t
            LEFT JOIN FETCH b.lesson l
            LEFT JOIN FETCH l.topic lt
            LEFT JOIN FETCH b.exercise e
            LEFT JOIN FETCH e.quiz eq
            LEFT JOIN FETCH eq.topic eqt
            WHERE b.user.id = :userId
            ORDER BY b.createdAt DESC
            """)
    List<Bookmark> findAllDetailedByUserId(@Param("userId") Long userId);

    Optional<Bookmark> findByUserIdAndTargetKey(Long userId, String targetKey);

    Optional<Bookmark> findByIdAndUserId(Long id, Long userId);
}
