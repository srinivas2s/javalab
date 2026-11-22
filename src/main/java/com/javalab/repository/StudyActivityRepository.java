package com.javalab.repository;

import com.javalab.domain.entity.StudyActivity;
import com.javalab.domain.enums.StudyActivityType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StudyActivityRepository extends JpaRepository<StudyActivity, Long> {

    List<StudyActivity> findByUserIdAndActivityDateBetweenOrderByActivityDateAsc(Long userId, LocalDate start, LocalDate end);

    List<StudyActivity> findByUserIdOrderByActivityDateDesc(Long userId);

    boolean existsByUserIdAndActivityTypeAndReferenceKey(Long userId, StudyActivityType activityType, String referenceKey);
}
