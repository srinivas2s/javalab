package com.javalab.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI javaLabOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("JavaLab Learning Platform API")
                        .version("1.0.0")
                        .description("REST endpoints for JavaLab roadmap topics, lessons, quizzes, progress tracking, bookmarks, and learner preferences."));
    }
}
