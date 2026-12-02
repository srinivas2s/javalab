package com.javalab.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DsaSubmitRequest(
        @NotBlank(message = "Please enter your Solution class before submitting")
        @Size(max = 20000, message = "Code must be 20,000 characters or fewer")
        String code
) {
}
