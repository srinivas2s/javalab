package com.javalab.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KnowledgeCheckRequest(
        @NotBlank(message = "Please select an answer before checking")
        @Size(max = 255)
        String selectedAnswer
) {
}
