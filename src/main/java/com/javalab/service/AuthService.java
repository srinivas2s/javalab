package com.javalab.service;

import com.javalab.domain.entity.User;
import com.javalab.domain.entity.UserPreference;
import com.javalab.domain.enums.ThemeMode;
import com.javalab.dto.request.RegisterRequest;
import com.javalab.exception.BusinessValidationException;
import com.javalab.exception.DuplicateResourceException;
import com.javalab.repository.UserPreferenceRepository;
import com.javalab.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            UserPreferenceRepository preferenceRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessValidationException("Passwords do not match");
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with that email already exists");
        }

        User user = new User(
                normalizedEmail,
                passwordEncoder.encode(request.getPassword()),
                request.getDisplayName().trim()
        );
        User savedUser = userRepository.save(user);

        String goal = request.getLearningGoal() == null || request.getLearningGoal().isBlank()
                ? "Build strong core Java foundations"
                : request.getLearningGoal().trim();

        UserPreference preference = new UserPreference(savedUser, goal, ThemeMode.LIGHT, 20);
        preferenceRepository.save(preference);
        return savedUser;
    }
}
