package com.javalab.controller.web;

import com.javalab.domain.enums.ThemeMode;
import com.javalab.dto.request.UpdateProfileRequest;
import com.javalab.dto.response.ProfileDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ProfileController {

    private final ProfileService profileService;
    private final CurrentUserService currentUserService;

    public ProfileController(ProfileService profileService, CurrentUserService currentUserService) {
        this.profileService = profileService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/profile")
    public String profilePage(@RequestParam(required = false) String saved, Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        ProfileDto profile = profileService.getProfile(userId);
        UpdateProfileRequest form = new UpdateProfileRequest(
                profile.displayName(),
                profile.learningGoal(),
                profile.theme(),
                profile.dailyGoalMinutes()
        );
        model.addAttribute("profile", profile);
        model.addAttribute("profileForm", form);
        model.addAttribute("themes", ThemeMode.values());
        model.addAttribute("saved", saved != null);
        return "learner/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(
            @Valid @ModelAttribute("profileForm") UpdateProfileRequest profileForm,
            BindingResult bindingResult,
            Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        if (bindingResult.hasErrors()) {
            model.addAttribute("profile", profileService.getProfile(userId));
            model.addAttribute("themes", ThemeMode.values());
            model.addAttribute("saved", false);
            return "learner/profile";
        }
        profileService.updateProfile(userId, profileForm);
        return "redirect:/profile?saved=true";
    }
}
