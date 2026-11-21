package com.javalab.domain.entity;

import com.javalab.domain.enums.StudyActivityType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "study_activities")
public class StudyActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "study_activities_seq_gen")
    @SequenceGenerator(name = "study_activities_seq_gen", sequenceName = "study_activities_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "activity_date", nullable = false)
    private LocalDate activityDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 32)
    private StudyActivityType activityType;

    @Column(name = "reference_key", nullable = false, length = 64)
    private String referenceKey;

    @Column(name = "minutes_spent", nullable = false)
    private int minutesSpent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public StudyActivity() {
    }

    public StudyActivity(User user, LocalDate activityDate, StudyActivityType activityType, String referenceKey, int minutesSpent) {
        this.user = user;
        this.activityDate = activityDate;
        this.activityType = activityType;
        this.referenceKey = referenceKey;
        this.minutesSpent = minutesSpent;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public LocalDate getActivityDate() {
        return activityDate;
    }

    public void setActivityDate(LocalDate activityDate) {
        this.activityDate = activityDate;
    }

    public StudyActivityType getActivityType() {
        return activityType;
    }

    public void setActivityType(StudyActivityType activityType) {
        this.activityType = activityType;
    }

    public String getReferenceKey() {
        return referenceKey;
    }

    public void setReferenceKey(String referenceKey) {
        this.referenceKey = referenceKey;
    }

    public int getMinutesSpent() {
        return minutesSpent;
    }

    public void setMinutesSpent(int minutesSpent) {
        this.minutesSpent = minutesSpent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
