package com.javalab.dto.response;

public record CodeRunResultDto(
        String status,
        boolean success,
        String stdout,
        String stderr,
        long executionMs
) {
}
