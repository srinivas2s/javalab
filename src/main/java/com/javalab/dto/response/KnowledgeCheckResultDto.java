package com.javalab.dto.response;

public record KnowledgeCheckResultDto(
        boolean correct,
        String selectedAnswer,
        String correctAnswer,
        String explanation,
        boolean knowledgeCheckPassed
) {
}
