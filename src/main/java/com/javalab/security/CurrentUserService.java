package com.javalab.security;

import com.javalab.domain.entity.User;
import com.javalab.exception.UnauthorizedAccessException;
import com.javalab.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<Long> findCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof LearnerUserDetails details) {
            return Optional.of(details.getId());
        }
        return userRepository.findByEmailIgnoreCase(auth.getName()).map(User::getId);
    }

    public Long requireCurrentUserId() {
        return findCurrentUserId()
                .orElseThrow(() -> new UnauthorizedAccessException("Authentication is required"));
    }

    public User requireCurrentUser() {
        Long userId = requireCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedAccessException("Authenticated user no longer exists"));
    }
}
