package com.javalab.service;

import com.javalab.domain.entity.User;
import com.javalab.domain.entity.UserPreference;
import com.javalab.domain.enums.ThemeMode;
import com.javalab.dto.request.UpdateProfileRequest;
import com.javalab.dto.response.ProfileDto;
import com.javalab.exception.ResourceNotFoundException;
import com.javalab.repository.UserPreferenceRepository;
import com.javalab.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;

    public ProfileService(UserRepository userRepository, UserPreferenceRepository preferenceRepository) {
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @Transactional(readOnly = true)
    public ProfileDto getProfile(Long userId) {
        User user = findUser(userId);
        UserPreference preference = findOrDefaultPreference(user);
        return toDto(user, preference);
    }

    @Transactional
    public ProfileDto updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        Instant now = Instant.now();
        user.setDisplayName(request.getDisplayName().trim());
        user.setUpdatedAt(now);
        userRepository.save(user);

        UserPreference preference = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> new UserPreference(user, request.getLearningGoal().trim(), request.getTheme(), request.getDailyGoalMinutes()));
        preference.setLearningGoal(request.getLearningGoal().trim());
        preference.setTheme(request.getTheme());
        preference.setDailyGoalMinutes(request.getDailyGoalMinutes());
        preference.setUpdatedAt(now);
        preferenceRepository.save(preference);

        return toDto(user, preference);
    }

    @Transactional
    public ProfileDto updateTheme(Long userId, ThemeMode theme) {
        User user = findUser(userId);
        Instant now = Instant.now();
        UserPreference preference = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> new UserPreference(user, "Build strong core Java foundations", theme, 20));
        preference.setTheme(theme);
        preference.setUpdatedAt(now);
        preferenceRepository.save(preference);
        return toDto(user, preference);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
    }

    private UserPreference findOrDefaultPreference(User user) {
        return preferenceRepository.findByUserId(user.getId())
                .orElseGet(() -> new UserPreference(user, "Build strong core Java foundations", ThemeMode.LIGHT, 20));
    }

    private ProfileDto toDto(User user, UserPreference preference) {
        return new ProfileDto(
                user.getId(),
                user.getDisplayName(),
                user.getEmail(),
                preference.getLearningGoal(),
                preference.getTheme(),
                preference.getDailyGoalMinutes(),
                user.getCreatedAt()
        );
    }
}
