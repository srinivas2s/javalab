package com.javalab.dto.response;

import java.time.LocalDate;

public record DailyStudyPointDto(
        LocalDate date,
        String dayLabel,
        int minutesStudied,
        int lessonsCompleted,
        int quizzesTaken
) {
}
