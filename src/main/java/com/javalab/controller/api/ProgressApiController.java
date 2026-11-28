package com.javalab.controller.api;

import com.javalab.dto.ApiResponse;
import com.javalab.dto.response.ProgressSummaryDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/progress")
@Tag(name = "Progress", description = "Learner progress metrics, streaks, weekly activity, and review picks")
public class ProgressApiController {

    private final ProgressService progressService;
    private final CurrentUserService currentUserService;

    public ProgressApiController(ProgressService progressService, CurrentUserService currentUserService) {
        this.progressService = progressService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Operation(summary = "Fetch authenticated learner's real persisted progress summary and weekly activity")
    public ApiResponse<ProgressSummaryDto> getProgress() {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(progressService.getProgressSummary(userId));
    }
}
