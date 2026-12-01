package com.javalab.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javalab.domain.entity.User;
import com.javalab.repository.ExerciseRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JavaLabWebAndApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private ExerciseRepository exerciseRepository;

    private final List<String> createdEmails = new ArrayList<>();

    @AfterEach
    void cleanUpTestUsers() {
        for (String email : createdEmails) {
            userRepository.findByEmailIgnoreCase(email).ifPresent(userRepository::delete);
        }
        createdEmails.clear();
    }

    @Test
    void publicRoutesWorkAndProtectedEndpointsEnforceAuth() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("JavaLab")));

        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());

        // Protected pages redirect to login when anonymous
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        // Protected APIs return 401 JSON instead of HTML redirect
        mockMvc.perform(get("/api/topics"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void fullLearnerJourneyAndCrossUserAuthorizationIsolation() throws Exception {
        String emailA = "alice+" + System.nanoTime() + "@javalab.test";
        String emailB = "bob+" + System.nanoTime() + "@javalab.test";
        createdEmails.add(emailA);
        createdEmails.add(emailB);

        // 1. Register User A
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("displayName", "Alice Dev")
                        .param("email", emailA)
                        .param("learningGoal", "Master Java 21 OOP")
                        .param("password", "StrongPass123!")
                        .param("confirmPassword", "StrongPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered=true"));

        User alice = userRepository.findByEmailIgnoreCase(emailA).orElseThrow();
        assertNotEquals("StrongPass123!", alice.getPasswordHash());
        assertTrue(alice.getPasswordHash().startsWith("$2"));

        // 2. Register User B
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("displayName", "Bob Tester")
                        .param("email", emailB)
                        .param("learningGoal", "Learn Testing")
                        .param("password", "StrongPass123!")
                        .param("confirmPassword", "StrongPass123!"))
                .andExpect(status().is3xxRedirection());

        // 3. Log in as Alice
        MockHttpSession aliceSession = loginAs(emailA, "StrongPass123!");

        // Dashboard renders cleanly with zero-data state
        mockMvc.perform(get("/dashboard").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alice Dev")))
                .andExpect(content().string(containsString("0 / ")));

        // Roadmap & Topic API return all 18 seeded topics
        MvcResult topicsRes = mockMvc.perform(get("/api/topics").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        JsonNode topicsJson = objectMapper.readTree(topicsRes.getResponse().getContentAsString());
        assertEquals(18, topicsJson.path("data").size());
        long firstTopicId = topicsJson.path("data").get(0).path("id").asLong();

        // 4. Open & complete a lesson
        Long lessonId = lessonRepository.findAllWithTopicOrderByRoadmap().get(0).getId();
        mockMvc.perform(get("/lessons/" + lessonId).session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("What you'll learn")));

        mockMvc.perform(post("/api/lessons/" + lessonId + "/complete")
                        .session(aliceSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completed").value(true))
                .andExpect(jsonPath("$.data.completedLessons").value(1));

        // 5. Fetch quiz without answer leakage, submit answers, verify score saved
        Long quizId = quizRepository.findAllWithTopicOrderByRoadmap().get(0).getId();
        MvcResult quizRes = mockMvc.perform(get("/api/quizzes/" + quizId).session(aliceSession))
                .andExpect(status().isOk())
                .andReturn();
        String quizBody = quizRes.getResponse().getContentAsString();
        assertFalse(quizBody.contains("correctAnswer"));

        var exercises = exerciseRepository.findByQuizIdOrderBySortOrderAsc(quizId);
        Map<Long, String> answers = new LinkedHashMap<>();
        for (var ex : exercises) {
            answers.put(ex.getId(), ex.getCorrectAnswer());
        }
        String submissionJson = objectMapper.writeValueAsString(Map.of("answers", answers, "durationSeconds", 45));

        MvcResult attemptRes = mockMvc.perform(post("/api/quizzes/" + quizId + "/attempts")
                        .session(aliceSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submissionJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.percentage").value(100))
                .andExpect(jsonPath("$.data.passed").value(true))
                .andReturn();
        long attemptId = objectMapper.readTree(attemptRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 6. Verify progress updated from real persisted records
        mockMvc.perform(get("/api/progress").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedLessons").value(1))
                .andExpect(jsonPath("$.data.totalQuizAttempts").value(1))
                .andExpect(jsonPath("$.data.currentStreakDays").value(1));

        // 7. Create bookmark
        MvcResult bmRes = mockMvc.perform(post("/api/bookmarks")
                        .session(aliceSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"TOPIC\",\"targetId\":" + firstTopicId + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long bookmarkId = objectMapper.readTree(bmRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 8. Cross-user authorization checks: Bob CANNOT read Alice's attempt or delete Alice's bookmark
        MockHttpSession bobSession = loginAs(emailB, "StrongPass123!");

        mockMvc.perform(get("/api/quizzes/attempts/" + attemptId).session(bobSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/practice/attempts/" + attemptId).session(bobSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/bookmarks/" + bookmarkId).session(bobSession).with(csrf()))
                .andExpect(status().isForbidden());

        // Bob's own progress remains untouched (0)
        mockMvc.perform(get("/api/progress").session(bobSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedLessons").value(0))
                .andExpect(jsonPath("$.data.totalQuizAttempts").value(0));

        // 9. Alice deletes her own bookmark & updates theme preference
        mockMvc.perform(delete("/api/bookmarks/" + bookmarkId).session(aliceSession).with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(patch("/api/profile/theme")
                        .session(aliceSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"theme\":\"DARK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.theme").value("DARK"));

        // Invalid profile update yields 400 validation error
        mockMvc.perform(put("/api/profile")
                        .session(aliceSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"\",\"learningGoal\":\"x\",\"theme\":\"DARK\",\"dailyGoalMinutes\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // Theme preference persists across subsequent rendered page loads
        mockMvc.perform(get("/dashboard").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-theme=\"dark\"")));

        // 10. Verify every remaining web view, static asset, and profile form post renders cleanly
        mockMvc.perform(get("/css/javalab.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("--accent")));
        mockMvc.perform(get("/js/javalab.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("initQuizRunner")));

        mockMvc.perform(get("/roadmap").param("q", "Streams").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Streams, Lambdas &amp; Optional")));
        mockMvc.perform(get("/topics/java-setup-and-syntax").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Java Setup &amp; Syntax")));
        mockMvc.perform(get("/practice").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Practice &amp; Quizzes")));
        mockMvc.perform(get("/practice/" + quizId).session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("quiz-runner")));
        mockMvc.perform(get("/practice/attempts/" + attemptId).session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Attempt Review")));
        mockMvc.perform(get("/progress").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("7-Day Study Activity")));
        mockMvc.perform(get("/bookmarks").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Saved Bookmarks")));
        mockMvc.perform(get("/profile").session(aliceSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Learner Settings")));

        mockMvc.perform(post("/profile")
                        .session(aliceSession)
                        .with(csrf())
                        .param("displayName", "Alice Updated")
                        .param("learningGoal", "Ship Spring Boot APIs")
                        .param("dailyGoalMinutes", "30")
                        .param("theme", "LIGHT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?saved=true"));

        mockMvc.perform(post("/logout").session(aliceSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"));
    }

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andReturn();
        return (MockHttpSession) loginResult.getRequest().getSession(false);
    }
}
