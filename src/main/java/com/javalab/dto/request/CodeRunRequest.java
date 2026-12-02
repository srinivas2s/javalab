package com.javalab.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CodeRunRequest(
        @NotBlank(message = "Please enter Java code to run")
        @Size(max = 20000, message = "Code must be 20,000 characters or fewer")
        String code,

        @Size(max = 4000, message = "Standard input must be 4,000 characters or fewer")
        String stdin
) {
}
