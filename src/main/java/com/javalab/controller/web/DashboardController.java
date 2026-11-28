package com.javalab.controller.web;

import com.javalab.dto.response.ProfileDto;
import com.javalab.dto.response.ProgressSummaryDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.JsonContentHelper;
import com.javalab.service.ProfileService;
import com.javalab.service.ProgressService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalTime;

@Controller
public class DashboardController {

    private final ProgressService progressService;
    private final ProfileService profileService;
    private final CurrentUserService currentUserService;
    private final JsonContentHelper jsonContentHelper;

    public DashboardController(
            ProgressService progressService,
            ProfileService profileService,
            CurrentUserService currentUserService,
            JsonContentHelper jsonContentHelper) {
        this.progressService = progressService;
        this.profileService = profileService;
        this.currentUserService = currentUserService;
        this.jsonContentHelper = jsonContentHelper;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        ProgressSummaryDto summary = progressService.getProgressSummary(userId);
        ProfileDto profile = profileService.getProfile(userId);

        int hour = LocalTime.now().getHour();
        String greeting = hour < 12 ? "Good morning" : (hour < 17 ? "Good afternoon" : "Good evening");

        model.addAttribute("greeting", greeting);
        model.addAttribute("profile", profile);
        model.addAttribute("summary", summary);
        model.addAttribute("weeklyActivityJson", jsonContentHelper.toJson(summary.weeklyActivity()));
        model.addAttribute("highlightTopics", summary.topicProgress().stream().limit(6).toList());
        model.addAttribute("hasAnyActivity",
                summary.completedLessons() > 0 || summary.totalQuizAttempts() > 0 || summary.totalStudyMinutes() > 0);
        return "learner/dashboard";
    }
}
