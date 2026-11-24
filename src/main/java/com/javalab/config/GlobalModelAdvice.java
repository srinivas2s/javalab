package com.javalab.config;

import com.javalab.domain.enums.ThemeMode;
import com.javalab.repository.UserPreferenceRepository;
import com.javalab.security.CurrentUserService;
import com.javalab.security.LearnerUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@ControllerAdvice(basePackages = "com.javalab.controller.web")
public class GlobalModelAdvice {

    private static final DateTimeFormatter DATE_TIME_FMT =
            DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.ENGLISH).withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH).withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter SHORT_DATE_FMT =
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH).withZone(ZoneId.systemDefault());

    private final CurrentUserService currentUserService;
    private final UserPreferenceRepository preferenceRepository;
    private final DemoProperties demoProperties;

    public GlobalModelAdvice(
            CurrentUserService currentUserService,
            UserPreferenceRepository preferenceRepository,
            DemoProperties demoProperties) {
        this.currentUserService = currentUserService;
        this.preferenceRepository = preferenceRepository;
        this.demoProperties = demoProperties;
    }

    @ModelAttribute("currentUri")
    public String currentUri(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("currentTheme")
    public String currentTheme() {
        return currentUserService.findCurrentUserId()
                .flatMap(preferenceRepository::findByUserId)
                .map(pref -> pref.getTheme().name().toLowerCase())
                .orElse(ThemeMode.LIGHT.name().toLowerCase());
    }

    @ModelAttribute("currentUserDisplayName")
    public String currentUserDisplayName() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LearnerUserDetails details) {
            return details.getDisplayName();
        }
        return "";
    }

    @ModelAttribute("demoEnabled")
    public boolean demoEnabled() {
        return demoProperties.isConfigured();
    }

    @ModelAttribute("demoEmail")
    public String demoEmail() {
        return demoProperties.isConfigured() ? demoProperties.getEmail() : "";
    }

    @ModelAttribute("isAuthenticated")
    public boolean isAuthenticated() {
        return currentUserService.findCurrentUserId().isPresent();
    }

    @ModelAttribute("dateFmt")
    public DateFormatterHelper dateFmt() {
        return new DateFormatterHelper();
    }

    public static class DateFormatterHelper {
        public String dateTime(Instant instant) {
            return instant == null ? "" : DATE_TIME_FMT.format(instant);
        }

        public String date(Instant instant) {
            return instant == null ? "" : DATE_FMT.format(instant);
        }

        public String shortDate(Instant instant) {
            return instant == null ? "" : SHORT_DATE_FMT.format(instant);
        }
    }
}
