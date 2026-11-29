package com.javalab.controller.web;

import com.javalab.dto.response.ProgressSummaryDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.JsonContentHelper;
import com.javalab.service.ProgressService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ProgressController {

    private final ProgressService progressService;
    private final CurrentUserService currentUserService;
    private final JsonContentHelper jsonContentHelper;

    public ProgressController(
            ProgressService progressService,
            CurrentUserService currentUserService,
            JsonContentHelper jsonContentHelper) {
        this.progressService = progressService;
        this.currentUserService = currentUserService;
        this.jsonContentHelper = jsonContentHelper;
    }

    @GetMapping("/progress")
    public String progress(Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        ProgressSummaryDto summary = progressService.getProgressSummary(userId);
        model.addAttribute("summary", summary);
        model.addAttribute("weeklyActivityJson", jsonContentHelper.toJson(summary.weeklyActivity()));
        return "learner/progress";
    }
}
