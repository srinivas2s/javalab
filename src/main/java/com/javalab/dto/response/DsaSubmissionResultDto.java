package com.javalab.dto.response;

import java.util.List;

public record DsaSubmissionResultDto(
        Long submissionId,
        String status,
        boolean allPassed,
        int passedTests,
        int totalTests,
        long executionMs,
        String compilerOutput,
        String debugStdout,
        List<DsaTestCaseResultDto> testCases
) {
}
