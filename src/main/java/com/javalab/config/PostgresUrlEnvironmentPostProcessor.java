package com.javalab.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Resolves PostgreSQL datasource configuration from cloud connection URIs
 * (DATABASE_URL / POSTGRES_URL / POSTGRES_URL_NON_POOLING / DATABASE_URL_UNPOOLED)
 * or explicit DB_URL, and falls back to an ephemeral in-memory H2 database in
 * PostgreSQL mode when deployed as a demo without any database link configured.
 */
public class PostgresUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String DEMO_H2_URL =
            "jdbc:h2:mem:javalabdemo;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.acceptsProfiles(Profiles.of("local", "test"))) {
            return;
        }

        String explicitDbUrl = environment.getProperty("DB_URL");
        if (explicitDbUrl != null && !explicitDbUrl.isBlank()) {
            if (!explicitDbUrl.startsWith("jdbc:")
                    && (explicitDbUrl.startsWith("postgres://") || explicitDbUrl.startsWith("postgresql://"))) {
                applyParsedUri(environment, explicitDbUrl);
            }
            return;
        }

        String candidate = firstNonBlank(
                environment.getProperty("POSTGRES_URL_NON_POOLING"),
                environment.getProperty("DATABASE_URL_UNPOOLED"),
                environment.getProperty("POSTGRES_URL"),
                environment.getProperty("DATABASE_URL")
        );
        if (candidate != null) {
            applyParsedUri(environment, candidate);
            return;
        }

        String explicitDbPassword = environment.getProperty("DB_PASSWORD");
        if (explicitDbPassword != null && !explicitDbPassword.isBlank()) {
            // Respect explicit local/self-hosted PostgreSQL setup using application.yml defaults
            return;
        }

        Map<String, Object> demoFallback = new HashMap<>();
        demoFallback.put("spring.datasource.url", DEMO_H2_URL);
        demoFallback.put("spring.datasource.driver-class-name", "org.h2.Driver");
        demoFallback.put("spring.datasource.username", "sa");
        demoFallback.put("spring.datasource.password", "");
        environment.getPropertySources().addFirst(new MapPropertySource("demoH2Fallback", demoFallback));
        System.out.println("[JavaLab Demo Mode] No PostgreSQL connection configured — booting with in-memory H2 (PostgreSQL mode). Set DB_URL, POSTGRES_URL, or DATABASE_URL for persistent storage.");
    }

    private void applyParsedUri(ConfigurableEnvironment environment, String rawUri) {
        try {
            URI uri = URI.create(rawUri.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equals("postgres") && !scheme.equals("postgresql"))) {
                return;
            }
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return;
            }
            int port = uri.getPort() > 0 ? uri.getPort() : 5432;
            String path = uri.getPath() == null || uri.getPath().isBlank() ? "/postgres" : uri.getPath();
            String sanitizedQuery = sanitizePgQuery(uri.getRawQuery());

            Map<String, Object> overrides = new HashMap<>();
            overrides.put("spring.datasource.url", "jdbc:postgresql://" + host + ":" + port + path + sanitizedQuery);

            String userInfo = uri.getRawUserInfo();
            if (userInfo != null && !userInfo.isBlank()) {
                String[] parts = userInfo.split(":", 2);
                String existingUser = environment.getProperty("DB_USERNAME");
                if (existingUser == null || existingUser.isBlank()) {
                    overrides.put("spring.datasource.username", URLDecoder.decode(parts[0], StandardCharsets.UTF_8));
                }
                if (parts.length > 1) {
                    String existingPass = environment.getProperty("DB_PASSWORD");
                    if (existingPass == null || existingPass.isBlank()) {
                        overrides.put("spring.datasource.password", URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
                    }
                }
            }

            environment.getPropertySources().addFirst(new MapPropertySource("cloudPostgresUrl", overrides));
        } catch (IllegalArgumentException ignored) {
        }
    }

    private String sanitizePgQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return "";
        }
        String filtered = Arrays.stream(rawQuery.split("&"))
                .filter(p -> !p.isBlank())
                .filter(p -> !p.startsWith("pgbouncer=") && !p.startsWith("connection_limit=")
                        && !p.startsWith("schema=") && !p.startsWith("supa="))
                .collect(Collectors.joining("&"));
        return filtered.isEmpty() ? "" : "?" + filtered;
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }
}
