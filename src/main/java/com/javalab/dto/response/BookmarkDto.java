package com.javalab.dto.response;

import com.javalab.domain.enums.BookmarkTargetType;

import java.time.Instant;

public record BookmarkDto(
        Long id,
        BookmarkTargetType targetType,
        Long targetId,
        String title,
        String subtitle,
        String targetUrl,
        String badge,
        String note,
        Instant createdAt
) {
}
