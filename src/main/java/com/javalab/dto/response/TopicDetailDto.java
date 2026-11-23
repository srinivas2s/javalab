package com.javalab.dto.response;

import java.util.List;

public record TopicDetailDto(
        TopicSummaryDto topic,
        List<LessonSummaryDto> lessons,
        QuizSummaryDto quiz
) {
}
