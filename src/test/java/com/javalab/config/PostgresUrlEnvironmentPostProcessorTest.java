package com.javalab.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class PostgresUrlEnvironmentPostProcessorTest {

    private final PostgresUrlEnvironmentPostProcessor processor = new PostgresUrlEnvironmentPostProcessor();

    @Test
    void translatesCloudPostgresUriIntoSpringDatasourceProperties() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("DATABASE_URL", "postgresql://javalab_user:s3cr%23t@ep-cool-123.us-east-2.aws.neon.tech:5432/javalab?sslmode=require&pgbouncer=true");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertEquals(
                "jdbc:postgresql://ep-cool-123.us-east-2.aws.neon.tech:5432/javalab?sslmode=require",
                env.getProperty("spring.datasource.url")
        );
        assertEquals("javalab_user", env.getProperty("spring.datasource.username"));
        assertEquals("s3cr#t", env.getProperty("spring.datasource.password"));
    }

    @Test
    void skipsTranslationUnderLocalAndTestProfiles() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("local");
        env.setProperty("DATABASE_URL", "postgres://user:pass@host:5432/db");

        processor.postProcessEnvironment(env, new SpringApplication());

        assertNull(env.getProperty("spring.datasource.url"));
    }
}
