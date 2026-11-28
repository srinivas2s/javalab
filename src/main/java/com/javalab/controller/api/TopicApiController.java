package com.javalab.controller.api;

import com.javalab.domain.enums.Difficulty;
import com.javalab.dto.ApiResponse;
import com.javalab.dto.response.TopicDetailDto;
import com.javalab.dto.response.TopicSummaryDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.CurriculumService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
@Tag(name = "Topics", description = "Java roadmap modules, topic catalogue, and prerequisites")
public class TopicApiController {

    private final CurriculumService curriculumService;
    private final CurrentUserService currentUserService;

    public TopicApiController(CurriculumService curriculumService, CurrentUserService currentUserService) {
        this.curriculumService = curriculumService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Operation(summary = "List roadmap topics with optional search, difficulty, status, and bookmark filters")
    public ApiResponse<List<TopicSummaryDto>> listTopics(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean bookmarked) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(curriculumService.listTopics(userId, q, difficulty, status, bookmarked));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a topic's lessons, quiz summary, and learner completion status")
    public ApiResponse<TopicDetailDto> getTopic(@PathVariable Long id) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(curriculumService.getTopicDetail(userId, id));
    }
}
