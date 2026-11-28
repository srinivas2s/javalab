package com.javalab.controller.api;

import com.javalab.dto.ApiResponse;
import com.javalab.dto.request.UpdateProfileRequest;
import com.javalab.dto.request.UpdateThemeRequest;
import com.javalab.dto.response.ProfileDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
@Tag(name = "Profile", description = "Learner display name, learning goal, and theme preferences")
public class ProfileApiController {

    private final ProfileService profileService;
    private final CurrentUserService currentUserService;

    public ProfileApiController(ProfileService profileService, CurrentUserService currentUserService) {
        this.profileService = profileService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Operation(summary = "Get the signed-in learner's profile and preferences")
    public ApiResponse<ProfileDto> getProfile() {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(profileService.getProfile(userId));
    }

    @PutMapping
    @Operation(summary = "Update display name, learning goal, daily study target, and theme")
    public ApiResponse<ProfileDto> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok("Profile preferences updated", profileService.updateProfile(userId, request));
    }

    @PatchMapping("/theme")
    @Operation(summary = "Persist the learner's selected LIGHT or DARK theme")
    public ApiResponse<ProfileDto> updateTheme(@Valid @RequestBody UpdateThemeRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok("Theme updated", profileService.updateTheme(userId, request.theme()));
    }
}
