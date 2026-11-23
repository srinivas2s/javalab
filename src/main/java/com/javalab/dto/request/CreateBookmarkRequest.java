package com.javalab.dto.request;

import com.javalab.domain.enums.BookmarkTargetType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBookmarkRequest(
        @NotNull(message = "Bookmark target type is required")
        BookmarkTargetType targetType,
        @NotNull(message = "Target id is required")
        Long targetId,
        @Size(max = 280, message = "Bookmark note must be 280 characters or fewer")
        String note
) {
}
