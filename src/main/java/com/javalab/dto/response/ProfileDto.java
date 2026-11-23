package com.javalab.dto.response;

import com.javalab.domain.enums.ThemeMode;

import java.time.Instant;

public record ProfileDto(
        Long id,
        String displayName,
        String email,
        String learningGoal,
        ThemeMode theme,
        int dailyGoalMinutes,
        Instant createdAt
) {
}
