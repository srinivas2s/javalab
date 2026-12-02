package com.javalab.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javalab.domain.entity.DsaProblem;
import com.javalab.domain.entity.DsaSubmission;
import com.javalab.domain.entity.StudyActivity;
import com.javalab.domain.entity.User;
import com.javalab.domain.enums.StudyActivityType;
import com.javalab.dto.response.CodeRunResultDto;
import com.javalab.dto.response.DsaExampleDto;
import com.javalab.dto.response.DsaProblemDetailDto;
import com.javalab.dto.response.DsaProblemSummaryDto;
import com.javalab.dto.response.DsaSubmissionResultDto;
import com.javalab.dto.response.DsaSubmissionSummaryDto;
import com.javalab.dto.response.DsaTestCaseResultDto;
import com.javalab.exception.ResourceNotFoundException;
import com.javalab.repository.DsaProblemRepository;
import com.javalab.repository.DsaSubmissionRepository;
import com.javalab.repository.StudyActivityRepository;
import com.javalab.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class DsaPlaygroundService {

    private static final String CASE_PREFIX = "__JAVALAB_CASE__|";
    private static final TypeReference<List<DsaExampleDto>> EXAMPLE_LIST_TYPE = new TypeReference<>() {};

    private final DsaProblemRepository problemRepository;
    private final DsaSubmissionRepository submissionRepository;
    private final StudyActivityRepository studyActivityRepository;
    private final UserRepository userRepository;
    private final JavaExecutionService executionService;
    private final ObjectMapper objectMapper;

    public DsaPlaygroundService(
            DsaProblemRepository problemRepository,
            DsaSubmissionRepository submissionRepository,
            StudyActivityRepository studyActivityRepository,
            UserRepository userRepository,
            JavaExecutionService executionService,
            ObjectMapper objectMapper) {
        this.problemRepository = problemRepository;
        this.submissionRepository = submissionRepository;
        this.studyActivityRepository = studyActivityRepository;
        this.userRepository = userRepository;
        this.executionService = executionService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<DsaProblemSummaryDto> listProblems(Long userId, String category, String difficulty, String status) {
        List<DsaProblem> problems = problemRepository.findAllByOrderBySortOrderAsc();
        List<DsaSubmission> submissions = submissionRepository.findAllWithProblemByUserIdOrderBySubmittedAtDesc(userId);

        Map<Long, List<DsaSubmission>> byProblem = new HashMap<>();
        for (DsaSubmission s : submissions) {
            byProblem.computeIfAbsent(s.getProblem().getId(), k -> new ArrayList<>()).add(s);
        }

        String catFilter = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);
        String diffFilter = difficulty == null ? "" : difficulty.trim().toUpperCase(Locale.ROOT);
        String statusFilter = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);

        List<DsaProblemSummaryDto> result = new ArrayList<>();
        for (DsaProblem p : problems) {
            List<DsaSubmission> subs = byProblem.getOrDefault(p.getId(), List.of());
            boolean anyPassed = subs.stream().anyMatch(s -> "PASSED".equals(s.getStatus()));
            String problemStatus = anyPassed ? "SOLVED" : (subs.isEmpty() ? "UNSOLVED" : "ATTEMPTED");

            if (!catFilter.isEmpty() && !p.getCategory().toLowerCase(Locale.ROOT).contains(catFilter)) {
                continue;
            }
            if (!diffFilter.isEmpty() && !p.getDifficulty().equalsIgnoreCase(diffFilter)) {
                continue;
            }
            if (!statusFilter.isEmpty() && !"ALL".equals(statusFilter) && !problemStatus.equals(statusFilter)) {
                continue;
            }

            result.add(new DsaProblemSummaryDto(
                    p.getId(),
                    p.getSlug(),
                    p.getTitle(),
                    p.getCategory(),
                    p.getDifficulty(),
                    p.getSortOrder(),
                    p.getEstimatedMinutes(),
                    problemStatus,
                    subs.size()
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public DsaProblemDetailDto getProblemDetail(Long userId, String slug) {
        DsaProblem problem = problemRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("DSA problem not found: " + slug));

        List<DsaSubmission> subs = submissionRepository.findByUserIdAndProblemIdOrderBySubmittedAtDesc(userId, problem.getId());
        boolean anyPassed = subs.stream().anyMatch(s -> "PASSED".equals(s.getStatus()));
        String status = anyPassed ? "SOLVED" : (subs.isEmpty() ? "UNSOLVED" : "ATTEMPTED");
        String savedCode = subs.isEmpty() ? problem.getStarterCode() : subs.get(0).getSourceCode();

        List<DsaSubmissionSummaryDto> recent = subs.stream()
                .limit(8)
                .map(s -> new DsaSubmissionSummaryDto(
                        s.getId(), s.getStatus(), s.getPassedTests(), s.getTotalTests(), s.getExecutionMs(), s.getSubmittedAt()
                ))
                .toList();

        return new DsaProblemDetailDto(
                problem.getId(),
                problem.getSlug(),
                problem.getTitle(),
                problem.getCategory(),
                problem.getDifficulty(),
                problem.getEstimatedMinutes(),
                problem.getDescription(),
                parseExamples(problem.getExamplesJson()),
                problem.getHintText(),
                problem.getStarterCode(),
                savedCode,
                status,
                recent
        );
    }

    public CodeRunResultDto runScratchpad(String code, String stdin) {
        return executionService.executeScratchpad(code, stdin);
    }

    @Transactional
    public DsaSubmissionResultDto submitSolution(Long userId, String slug, String code) {
        DsaProblem problem = problemRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("DSA problem not found: " + slug));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        CodeRunResultDto runResult = executionService.executeWithHarness(code, problem.getTestHarnessCode());

        List<DsaTestCaseResultDto> parsedCases = new ArrayList<>();
        StringBuilder debugOut = new StringBuilder();
        if (runResult.stdout() != null && !runResult.stdout().isEmpty()) {
            for (String line : runResult.stdout().split("\\R")) {
                if (line.startsWith(CASE_PREFIX)) {
                    DsaTestCaseResultDto parsed = parseCaseLine(line);
                    if (parsed != null) {
                        parsedCases.add(parsed);
                    }
                } else {
                    if (!debugOut.isEmpty()) debugOut.append('\n');
                    debugOut.append(line);
                }
            }
        }

        int passed = (int) parsedCases.stream().filter(DsaTestCaseResultDto::passed).count();
        int total = parsedCases.size();
        boolean allPassed = runResult.success() && total > 0 && passed == total;
        String finalStatus = !runResult.success()
                ? runResult.status()
                : (allPassed ? "PASSED" : "FAILED");

        DsaSubmission submission = new DsaSubmission();
        submission.setUser(user);
        submission.setProblem(problem);
        submission.setSourceCode(code);
        submission.setStatus(finalStatus);
        submission.setPassedTests(passed);
        submission.setTotalTests(total);
        submission.setExecutionMs(runResult.executionMs());
        submission.setCompilerOutput(runResult.stderr());
        submission.setSubmittedAt(Instant.now());

        DsaSubmission saved = submissionRepository.save(submission);

        if (allPassed) {
            String refKey = "DSA:" + problem.getId();
            if (!studyActivityRepository.existsByUserIdAndActivityTypeAndReferenceKey(
                    userId, StudyActivityType.DSA_SOLVED, refKey)) {
                studyActivityRepository.save(new StudyActivity(
                        user,
                        LocalDate.now(),
                        StudyActivityType.DSA_SOLVED,
                        refKey,
                        problem.getEstimatedMinutes()
                ));
            }
        }

        return new DsaSubmissionResultDto(
                saved.getId(),
                finalStatus,
                allPassed,
                passed,
                total,
                runResult.executionMs(),
                runResult.stderr(),
                debugOut.toString(),
                parsedCases
        );
    }

    private DsaTestCaseResultDto parseCaseLine(String line) {
        String[] parts = line.split("\\|", 6);
        if (parts.length < 6) {
            return null;
        }
        try {
            int idx = Integer.parseInt(parts[1]);
            boolean pass = "PASS".equals(parts[2]);
            return new DsaTestCaseResultDto(
                    idx,
                    pass,
                    decodeB64(parts[3]),
                    decodeB64(parts[4]),
                    decodeB64(parts[5])
            );
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String decodeB64(String raw) {
        return new String(Base64.getDecoder().decode(raw), StandardCharsets.UTF_8);
    }

    private List<DsaExampleDto> parseExamples(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, EXAMPLE_LIST_TYPE);
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }
}
