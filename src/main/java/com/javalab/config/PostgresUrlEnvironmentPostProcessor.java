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
 * Translates standard cloud PostgreSQL connection URIs (DATABASE_URL / POSTGRES_URL / POSTGRES_URL_NON_POOLING)
 * such as postgres://user:pass@host:5432/db?sslmode=require into Spring Boot datasource properties
 * whenever explicit DB_URL is not already configured.
 */
public class PostgresUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.acceptsProfiles(Profiles.of("local", "test"))) {
            return;
        }
        String explicitDbUrl = environment.getProperty("DB_URL");
        if (explicitDbUrl != null && !explicitDbUrl.isBlank()) {
            if (!explicitDbUrl.startsWith("jdbc:") && (explicitDbUrl.startsWith("postgres://") || explicitDbUrl.startsWith("postgresql://"))) {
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
        } else if ("1".equals(environment.getProperty("VERCEL")) || "true".equalsIgnoreCase(environment.getProperty("VERCEL"))) {
            System.err.println("[JavaLab Config Error] No PostgreSQL database URL found (DB_URL, POSTGRES_URL, or DATABASE_URL). Configure a cloud PostgreSQL database in Vercel Environment Variables.");
        }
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
                .filter(p -> !p.startsWith("pgbouncer=") && !p.startsWith("connection_limit=") && !p.startsWith("schema=") && !p.startsWith("supa="))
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
