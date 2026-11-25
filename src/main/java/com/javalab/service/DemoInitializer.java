package com.javalab.service;

import com.javalab.config.DemoProperties;
import com.javalab.domain.entity.User;
import com.javalab.domain.entity.UserPreference;
import com.javalab.domain.enums.ThemeMode;
import com.javalab.repository.UserPreferenceRepository;
import com.javalab.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
@Order(2)
public class DemoInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoInitializer.class);

    private final DemoProperties demoProperties;
    private final UserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoInitializer(
            DemoProperties demoProperties,
            UserRepository userRepository,
            UserPreferenceRepository preferenceRepository,
            PasswordEncoder passwordEncoder) {
        this.demoProperties = demoProperties;
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!demoProperties.isConfigured()) {
            return;
        }
        String email = demoProperties.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        User demoUser = new User(
                email,
                passwordEncoder.encode(demoProperties.getPassword()),
                demoProperties.getDisplayName()
        );
        User saved = userRepository.save(demoUser);
        preferenceRepository.save(new UserPreference(
                saved,
                "Complete the Core Java & OOP roadmap",
                ThemeMode.LIGHT,
                20
        ));
        log.info("Configured demo learner account ensured for {}", email);
    }
}
