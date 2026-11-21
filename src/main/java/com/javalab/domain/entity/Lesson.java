package com.javalab.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

@Entity
@Table(name = "lessons")
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "lessons_seq_gen")
    @SequenceGenerator(name = "lessons_seq_gen", sequenceName = "lessons_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "estimated_minutes", nullable = false)
    private int estimatedMinutes;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(name = "learning_objectives", nullable = false, columnDefinition = "TEXT")
    private String learningObjectives;

    @Column(name = "content_sections_json", nullable = false, columnDefinition = "TEXT")
    private String contentSectionsJson;

    @Column(name = "knowledge_check_prompt", nullable = false, columnDefinition = "TEXT")
    private String knowledgeCheckPrompt;

    @Column(name = "knowledge_check_code", columnDefinition = "TEXT")
    private String knowledgeCheckCode;

    @Column(name = "knowledge_check_options_json", nullable = false, columnDefinition = "TEXT")
    private String knowledgeCheckOptionsJson;

    @Column(name = "knowledge_check_answer", nullable = false, length = 255)
    private String knowledgeCheckAnswer;

    @Column(name = "knowledge_check_explanation", nullable = false, columnDefinition = "TEXT")
    private String knowledgeCheckExplanation;

    public Lesson() {
    }

    public Long getId() {
        return id;
    }

    public Topic getTopic() {
        return topic;
    }

    public void setTopic(Topic topic) {
        this.topic = topic;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public void setEstimatedMinutes(int estimatedMinutes) {
        this.estimatedMinutes = estimatedMinutes;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getLearningObjectives() {
        return learningObjectives;
    }

    public void setLearningObjectives(String learningObjectives) {
        this.learningObjectives = learningObjectives;
    }

    public String getContentSectionsJson() {
        return contentSectionsJson;
    }

    public void setContentSectionsJson(String contentSectionsJson) {
        this.contentSectionsJson = contentSectionsJson;
    }

    public String getKnowledgeCheckPrompt() {
        return knowledgeCheckPrompt;
    }

    public void setKnowledgeCheckPrompt(String knowledgeCheckPrompt) {
        this.knowledgeCheckPrompt = knowledgeCheckPrompt;
    }

    public String getKnowledgeCheckCode() {
        return knowledgeCheckCode;
    }

    public void setKnowledgeCheckCode(String knowledgeCheckCode) {
        this.knowledgeCheckCode = knowledgeCheckCode;
    }

    public String getKnowledgeCheckOptionsJson() {
        return knowledgeCheckOptionsJson;
    }

    public void setKnowledgeCheckOptionsJson(String knowledgeCheckOptionsJson) {
        this.knowledgeCheckOptionsJson = knowledgeCheckOptionsJson;
    }

    public String getKnowledgeCheckAnswer() {
        return knowledgeCheckAnswer;
    }

    public void setKnowledgeCheckAnswer(String knowledgeCheckAnswer) {
        this.knowledgeCheckAnswer = knowledgeCheckAnswer;
    }

    public String getKnowledgeCheckExplanation() {
        return knowledgeCheckExplanation;
    }

    public void setKnowledgeCheckExplanation(String knowledgeCheckExplanation) {
        this.knowledgeCheckExplanation = knowledgeCheckExplanation;
    }
}
