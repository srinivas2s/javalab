package com.javalab.controller.api;

import com.javalab.dto.ApiResponse;
import com.javalab.dto.request.KnowledgeCheckRequest;
import com.javalab.dto.request.LessonCompleteRequest;
import com.javalab.dto.response.KnowledgeCheckResultDto;
import com.javalab.dto.response.LessonCompletionDto;
import com.javalab.dto.response.LessonDetailDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.LessonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lessons")
@Tag(name = "Lessons", description = "Interactive lesson details, completion state, and knowledge checks")
public class LessonApiController {

    private final LessonService lessonService;
    private final CurrentUserService currentUserService;

    public LessonApiController(LessonService lessonService, CurrentUserService currentUserService) {
        this.lessonService = lessonService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch lesson objectives, code examples, navigation links, and learner state")
    public ApiResponse<LessonDetailDto> getLesson(@PathVariable Long id) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(lessonService.getLessonDetail(userId, id));
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Mark a lesson complete (or incomplete) for the authenticated learner")
    public ApiResponse<LessonCompletionDto> completeLesson(
            @PathVariable Long id,
            @RequestBody(required = false) LessonCompleteRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        boolean completed = request == null || request.resolveCompleted();
        LessonCompletionDto result = lessonService.setLessonCompletion(userId, id, completed);
        String msg = completed ? "Lesson marked complete" : "Lesson marked in progress";
        return ApiResponse.ok(msg, result);
    }

    @PostMapping("/{id}/knowledge-check")
    @Operation(summary = "Validate the lesson's inline knowledge check answer")
    public ApiResponse<KnowledgeCheckResultDto> checkKnowledge(
            @PathVariable Long id,
            @Valid @RequestBody KnowledgeCheckRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(lessonService.checkKnowledgeCheck(userId, id, request.selectedAnswer()));
    }
}
