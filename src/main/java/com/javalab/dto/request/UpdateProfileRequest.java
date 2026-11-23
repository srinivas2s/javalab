package com.javalab.dto.request;

import com.javalab.domain.enums.ThemeMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UpdateProfileRequest {

    @NotBlank(message = "Display name cannot be blank")
    @Size(min = 2, max = 80, message = "Display name must be between 2 and 80 characters")
    private String displayName;

    @NotBlank(message = "Learning goal cannot be blank")
    @Size(min = 4, max = 220, message = "Learning goal must be between 4 and 220 characters")
    private String learningGoal;

    @NotNull(message = "Theme selection is required")
    private ThemeMode theme = ThemeMode.LIGHT;

    @Min(value = 5, message = "Daily study goal must be at least 5 minutes")
    @Max(value = 240, message = "Daily study goal must be 240 minutes or fewer")
    private int dailyGoalMinutes = 20;

    public UpdateProfileRequest() {
    }

    public UpdateProfileRequest(String displayName, String learningGoal, ThemeMode theme, int dailyGoalMinutes) {
        this.displayName = displayName;
        this.learningGoal = learningGoal;
        this.theme = theme;
        this.dailyGoalMinutes = dailyGoalMinutes;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getLearningGoal() {
        return learningGoal;
    }

    public void setLearningGoal(String learningGoal) {
        this.learningGoal = learningGoal;
    }

    public ThemeMode getTheme() {
        return theme;
    }

    public void setTheme(ThemeMode theme) {
        this.theme = theme;
    }

    public int getDailyGoalMinutes() {
        return dailyGoalMinutes;
    }

    public void setDailyGoalMinutes(int dailyGoalMinutes) {
        this.dailyGoalMinutes = dailyGoalMinutes;
    }
}
