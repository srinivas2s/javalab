package com.javalab.controller.api;

import com.javalab.dto.ApiResponse;
import com.javalab.dto.request.QuizSubmissionRequest;
import com.javalab.dto.response.QuizAttemptDetailDto;
import com.javalab.dto.response.QuizDetailDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.QuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quizzes")
@Tag(name = "Quizzes", description = "Practice quizzes, exercise submissions, and attempt reviews")
public class QuizApiController {

    private final QuizService quizService;
    private final CurrentUserService currentUserService;

    public QuizApiController(QuizService quizService, CurrentUserService currentUserService) {
        this.quizService = quizService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Load quiz questions (without answers) and learner's recent attempts")
    public ApiResponse<QuizDetailDto> getQuiz(@PathVariable Long id) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(quizService.getQuizDetail(userId, id));
    }

    @PostMapping("/{id}/attempts")
    @Operation(summary = "Submit quiz answers, persist attempt, and receive graded explanations")
    public ResponseEntity<ApiResponse<QuizAttemptDetailDto>> submitAttempt(
            @PathVariable Long id,
            @Valid @RequestBody QuizSubmissionRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        QuizAttemptDetailDto result = quizService.submitQuizAttempt(userId, id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Quiz graded and saved", result));
    }

    @GetMapping("/attempts/{attemptId}")
    @Operation(summary = "Review a previously submitted quiz attempt belonging to the signed-in learner")
    public ApiResponse<QuizAttemptDetailDto> getAttempt(@PathVariable Long attemptId) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(quizService.getAttemptDetail(userId, attemptId));
    }
}
