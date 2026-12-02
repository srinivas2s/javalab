package com.javalab.repository;

import com.javalab.domain.entity.DsaSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DsaSubmissionRepository extends JpaRepository<DsaSubmission, Long> {

    @Query("SELECT s FROM DsaSubmission s JOIN FETCH s.problem p WHERE s.user.id = :userId ORDER BY s.submittedAt DESC")
    List<DsaSubmission> findAllWithProblemByUserIdOrderBySubmittedAtDesc(@Param("userId") Long userId);

    @Query("SELECT s FROM DsaSubmission s JOIN FETCH s.problem p WHERE s.user.id = :userId AND p.id = :problemId ORDER BY s.submittedAt DESC")
    List<DsaSubmission> findByUserIdAndProblemIdOrderBySubmittedAtDesc(@Param("userId") Long userId, @Param("problemId") Long problemId);
}
