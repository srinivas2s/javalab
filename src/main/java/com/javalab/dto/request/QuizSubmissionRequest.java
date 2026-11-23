package com.javalab.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;

import java.util.Map;

public record QuizSubmissionRequest(
        @NotEmpty(message = "Please answer at least one question before submitting")
        Map<Long, String> answers,
        @Min(value = 0, message = "Duration cannot be negative")
        @Max(value = 14400, message = "Duration out of range")
        Integer durationSeconds
) {
}
