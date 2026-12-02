package com.javalab.repository;

import com.javalab.domain.entity.DsaProblem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DsaProblemRepository extends JpaRepository<DsaProblem, Long> {

    List<DsaProblem> findAllByOrderBySortOrderAsc();

    Optional<DsaProblem> findBySlug(String slug);
}
