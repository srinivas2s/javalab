package com.javalab.controller.web;

import com.javalab.domain.enums.Difficulty;
import com.javalab.dto.response.QuizAttemptDetailDto;
import com.javalab.dto.response.QuizDetailDto;
import com.javalab.dto.response.QuizSummaryDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.JsonContentHelper;
import com.javalab.service.ProgressService;
import com.javalab.service.QuizService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class PracticeController {

    private final QuizService quizService;
    private final ProgressService progressService;
    private final CurrentUserService currentUserService;
    private final JsonContentHelper jsonContentHelper;

    public PracticeController(
            QuizService quizService,
            ProgressService progressService,
            CurrentUserService currentUserService,
            JsonContentHelper jsonContentHelper) {
        this.quizService = quizService;
        this.progressService = progressService;
        this.currentUserService = currentUserService;
        this.jsonContentHelper = jsonContentHelper;
    }

    @GetMapping("/practice")
    public String practiceHub(
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) String status,
            Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        List<QuizSummaryDto> quizzes = quizService.listQuizzes(userId, difficulty, status);
        var summary = progressService.getProgressSummary(userId);

        model.addAttribute("quizzes", quizzes);
        model.addAttribute("selectedDifficulty", difficulty == null ? "" : difficulty.name());
        model.addAttribute("selectedStatus", status == null ? "" : status);
        model.addAttribute("difficulties", Difficulty.values());
        model.addAttribute("recommendedReviews", summary.recommendedReviews());
        model.addAttribute("recentAttempts", summary.recentAttempts());
        return "learner/practice-hub";
    }

    @GetMapping("/practice/{quizId}")
    public String quizRunner(@PathVariable Long quizId, Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        QuizDetailDto quizDetail = quizService.getQuizDetail(userId, quizId);
        model.addAttribute("quizDetail", quizDetail);
        model.addAttribute("questionsJson", jsonContentHelper.toJson(quizDetail.questions()));
        return "learner/quiz";
    }

    @GetMapping("/practice/attempts/{attemptId}")
    public String reviewAttempt(@PathVariable Long attemptId, Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        QuizAttemptDetailDto attempt = quizService.getAttemptDetail(userId, attemptId);
        model.addAttribute("attempt", attempt);
        return "learner/quiz-attempt-review";
    }
}
