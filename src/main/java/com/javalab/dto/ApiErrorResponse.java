package com.javalab.dto;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        boolean success,
        String code,
        String message,
        Map<String, String> fieldErrors,
        Instant timestamp
) {
    public static ApiErrorResponse of(String code, String message) {
        return new ApiErrorResponse(false, code, message, Map.of(), Instant.now());
    }

    public static ApiErrorResponse of(String code, String message, Map<String, String> fieldErrors) {
        return new ApiErrorResponse(false, code, message, fieldErrors == null ? Map.of() : fieldErrors, Instant.now());
    }
}
