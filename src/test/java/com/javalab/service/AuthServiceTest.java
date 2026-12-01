package com.javalab.service;

import com.javalab.domain.entity.User;
import com.javalab.domain.entity.UserPreference;
import com.javalab.dto.request.RegisterRequest;
import com.javalab.exception.BusinessValidationException;
import com.javalab.exception.DuplicateResourceException;
import com.javalab.repository.UserPreferenceRepository;
import com.javalab.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserPreferenceRepository preferenceRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerRejectsMismatchedPasswords() {
        RegisterRequest req = new RegisterRequest();
        req.setDisplayName("Priya");
        req.setEmail("priya@example.com");
        req.setPassword("secret1234");
        req.setConfirmPassword("different");

        assertThrows(BusinessValidationException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest req = new RegisterRequest();
        req.setDisplayName("Priya");
        req.setEmail("PRIYA@example.com");
        req.setPassword("secret1234");
        req.setConfirmPassword("secret1234");

        when(userRepository.existsByEmailIgnoreCase("priya@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerHashesPasswordAndCreatesDefaultPreferences() {
        RegisterRequest req = new RegisterRequest();
        req.setDisplayName("  Priya Sharma  ");
        req.setEmail("  PRIYA@Example.com ");
        req.setPassword("secret1234");
        req.setConfirmPassword("secret1234");
        req.setLearningGoal("Master Java 21 Streams");

        when(userRepository.existsByEmailIgnoreCase("priya@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret1234")).thenReturn("$2a$10$hashedvalue");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = authService.register(req);

        assertEquals("priya@example.com", saved.getEmail());
        assertEquals("Priya Sharma", saved.getDisplayName());
        assertEquals("$2a$10$hashedvalue", saved.getPasswordHash());
        assertNotEquals("secret1234", saved.getPasswordHash());

        ArgumentCaptor<UserPreference> prefCaptor = ArgumentCaptor.forClass(UserPreference.class);
        verify(preferenceRepository).save(prefCaptor.capture());
        assertEquals("Master Java 21 Streams", prefCaptor.getValue().getLearningGoal());
        assertEquals(20, prefCaptor.getValue().getDailyGoalMinutes());
    }
}
