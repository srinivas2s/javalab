package com.javalab.dto.response;

import java.util.List;

public record LessonSectionDto(
        String heading,
        List<String> paragraphs,
        String codeTitle,
        String codeSnippet,
        String calloutType,
        String calloutText
) {
}
