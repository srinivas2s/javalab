package com.javalab.dto.request;

import com.javalab.domain.enums.ThemeMode;
import jakarta.validation.constraints.NotNull;

public record UpdateThemeRequest(
        @NotNull(message = "Theme must be LIGHT or DARK")
        ThemeMode theme
) {
}
