package com.javalab.controller.api;

import com.javalab.dto.ApiResponse;
import com.javalab.dto.request.CodeRunRequest;
import com.javalab.dto.request.DsaSubmitRequest;
import com.javalab.dto.response.CodeRunResultDto;
import com.javalab.dto.response.DsaProblemDetailDto;
import com.javalab.dto.response.DsaProblemSummaryDto;
import com.javalab.dto.response.DsaSubmissionResultDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.DsaPlaygroundService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/playground")
@Tag(name = "Playground & DSA", description = "Live Java 21 sandbox runner and DSA practice challenges")
public class PlaygroundApiController {

    private final DsaPlaygroundService playgroundService;
    private final CurrentUserService currentUserService;

    public PlaygroundApiController(DsaPlaygroundService playgroundService, CurrentUserService currentUserService) {
        this.playgroundService = playgroundService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/problems")
    @Operation(summary = "List seeded DSA practice problems with learner solved status")
    public ApiResponse<List<DsaProblemSummaryDto>> listProblems(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String status) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(playgroundService.listProblems(userId, category, difficulty, status));
    }

    @GetMapping("/problems/{slug}")
    @Operation(summary = "Get DSA problem statement, examples, starter code, and learner submissions")
    public ApiResponse<DsaProblemDetailDto> getProblem(@PathVariable String slug) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(playgroundService.getProblemDetail(userId, slug));
    }

    @PostMapping("/run")
    @Operation(summary = "Compile and run free-form Java 21 code in the sandbox")
    public ApiResponse<CodeRunResultDto> runScratchpad(@Valid @RequestBody CodeRunRequest request) {
        currentUserService.requireCurrentUserId();
        return ApiResponse.ok(playgroundService.runScratchpad(request.code(), request.stdin()));
    }

    @PostMapping("/problems/{slug}/submit")
    @Operation(summary = "Compile, run against DSA test cases, and save learner submission")
    public ApiResponse<DsaSubmissionResultDto> submitDsa(
            @PathVariable String slug,
            @Valid @RequestBody DsaSubmitRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(playgroundService.submitSolution(userId, slug, request.code()));
    }
}
