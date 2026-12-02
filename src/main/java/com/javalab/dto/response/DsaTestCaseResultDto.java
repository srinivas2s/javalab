package com.javalab.dto.response;

public record DsaTestCaseResultDto(
        int caseNumber,
        boolean passed,
        String input,
        String expected,
        String actual
) {
}
