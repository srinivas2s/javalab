package com.javalab.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javalab.domain.entity.User;
import com.javalab.repository.ExerciseRepository;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JavaLabWebAndApiIntegrationTest {

    private static final Pattern CSRF_META_PATTERN =
            Pattern.compile("<meta name=\"_csrf\" content=\"([^\"]+)\"");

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

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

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

        // 1. Register User A via real CSRF + JDBC Session
        SessionAndCsrf regSessionA = openAnonymousCsrf("/register");
        mockMvc.perform(post("/register")
                        .cookie(regSessionA.cookie())
                        .param("_csrf", regSessionA.csrfToken())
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
        SessionAndCsrf regSessionB = openAnonymousCsrf("/register");
        mockMvc.perform(post("/register")
                        .cookie(regSessionB.cookie())
                        .param("_csrf", regSessionB.csrfToken())
                        .param("displayName", "Bob Tester")
                        .param("email", emailB)
                        .param("learningGoal", "Learn Testing")
                        .param("password", "StrongPass123!")
                        .param("confirmPassword", "StrongPass123!"))
                .andExpect(status().is3xxRedirection());

        // 3. Log in as Alice (backed by JDBC session cookie)
        Cookie aliceCookie = loginAs(emailA, "StrongPass123!");

        mockMvc.perform(get("/dashboard").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alice Dev")))
                .andExpect(content().string(containsString("0 / ")));

        MvcResult topicsRes = mockMvc.perform(get("/api/topics").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        JsonNode topicsJson = objectMapper.readTree(topicsRes.getResponse().getContentAsString());
        assertEquals(18, topicsJson.path("data").size());
        long firstTopicId = topicsJson.path("data").get(0).path("id").asLong();

        // 4. Open & complete a lesson
        Long lessonId = lessonRepository.findAllWithTopicOrderByRoadmap().get(0).getId();
        String aliceCsrf = csrfFor(aliceCookie, "/lessons/" + lessonId);

        mockMvc.perform(get("/lessons/" + lessonId).cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("What you'll learn")));

        mockMvc.perform(post("/api/lessons/" + lessonId + "/complete")
                        .cookie(aliceCookie)
                        .header("X-CSRF-TOKEN", aliceCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completed").value(true))
                .andExpect(jsonPath("$.data.completedLessons").value(1));

        // 5. Fetch quiz without answer leakage, submit answers, verify score saved
        Long quizId = quizRepository.findAllWithTopicOrderByRoadmap().get(0).getId();
        MvcResult quizRes = mockMvc.perform(get("/api/quizzes/" + quizId).cookie(aliceCookie))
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
                        .cookie(aliceCookie)
                        .header("X-CSRF-TOKEN", aliceCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(submissionJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.percentage").value(100))
                .andExpect(jsonPath("$.data.passed").value(true))
                .andReturn();
        long attemptId = objectMapper.readTree(attemptRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 6. Verify progress updated from real persisted records
        mockMvc.perform(get("/api/progress").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedLessons").value(1))
                .andExpect(jsonPath("$.data.totalQuizAttempts").value(1))
                .andExpect(jsonPath("$.data.currentStreakDays").value(1));

        // 7. Create bookmark
        MvcResult bmRes = mockMvc.perform(post("/api/bookmarks")
                        .cookie(aliceCookie)
                        .header("X-CSRF-TOKEN", aliceCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"TOPIC\",\"targetId\":" + firstTopicId + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        long bookmarkId = objectMapper.readTree(bmRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 8. Cross-user authorization checks: Bob CANNOT read Alice's attempt or delete Alice's bookmark
        Cookie bobCookie = loginAs(emailB, "StrongPass123!");
        String bobCsrf = csrfFor(bobCookie, "/dashboard");

        mockMvc.perform(get("/api/quizzes/attempts/" + attemptId).cookie(bobCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/practice/attempts/" + attemptId).cookie(bobCookie))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/bookmarks/" + bookmarkId)
                        .cookie(bobCookie)
                        .header("X-CSRF-TOKEN", bobCsrf))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/progress").cookie(bobCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedLessons").value(0))
                .andExpect(jsonPath("$.data.totalQuizAttempts").value(0));

        // 9. Alice deletes her own bookmark & updates theme preference
        mockMvc.perform(delete("/api/bookmarks/" + bookmarkId)
                        .cookie(aliceCookie)
                        .header("X-CSRF-TOKEN", aliceCsrf))
                .andExpect(status().isNoContent());

        mockMvc.perform(patch("/api/profile/theme")
                        .cookie(aliceCookie)
                        .header("X-CSRF-TOKEN", aliceCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"theme\":\"DARK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.theme").value("DARK"));

        mockMvc.perform(put("/api/profile")
                        .cookie(aliceCookie)
                        .header("X-CSRF-TOKEN", aliceCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"\",\"learningGoal\":\"x\",\"theme\":\"DARK\",\"dailyGoalMinutes\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(get("/dashboard").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-theme=\"dark\"")));

        // 10. Verify every remaining web view, static asset, and profile form post renders cleanly
        mockMvc.perform(get("/css/javalab.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("--accent")));
        mockMvc.perform(get("/js/javalab.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("initQuizRunner")));

        mockMvc.perform(get("/roadmap").param("q", "Streams").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Streams, Lambdas &amp; Optional")));
        mockMvc.perform(get("/topics/java-setup-and-syntax").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Java Setup &amp; Syntax")));
        mockMvc.perform(get("/practice").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Practice &amp; Quizzes")));
        mockMvc.perform(get("/practice/" + quizId).cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("quiz-runner")));
        mockMvc.perform(get("/practice/attempts/" + attemptId).cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Attempt Review")));
        mockMvc.perform(get("/progress").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("7-Day Study Activity")));
        mockMvc.perform(get("/bookmarks").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Saved Bookmarks")));
        mockMvc.perform(get("/profile").cookie(aliceCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Learner Settings")));

        mockMvc.perform(post("/profile")
                        .cookie(aliceCookie)
                        .param("_csrf", aliceCsrf)
                        .param("displayName", "Alice Updated")
                        .param("learningGoal", "Ship Spring Boot APIs")
                        .param("dailyGoalMinutes", "30")
                        .param("theme", "LIGHT"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile?saved=true"));

        mockMvc.perform(post("/logout")
                        .cookie(aliceCookie)
                        .param("_csrf", aliceCsrf))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"));
    }

    private SessionAndCsrf openAnonymousCsrf(String path) throws Exception {
        MvcResult res = mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = res.getResponse().getCookie("SESSION");
        assertNotNull(cookie, "Expected SESSION cookie from JDBC session filter");
        String csrf = extractCsrf(res.getResponse().getContentAsString());
        return new SessionAndCsrf(cookie, csrf);
    }

    private String csrfFor(Cookie sessionCookie, String path) throws Exception {
        MvcResult res = mockMvc.perform(get(path).cookie(sessionCookie))
                .andExpect(status().isOk())
                .andReturn();
        return extractCsrf(res.getResponse().getContentAsString());
    }

    private Cookie loginAs(String email, String password) throws Exception {
        SessionAndCsrf loginPage = openAnonymousCsrf("/login");
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .cookie(loginPage.cookie())
                        .param("_csrf", loginPage.csrfToken())
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andReturn();
        Cookie authedCookie = loginResult.getResponse().getCookie("SESSION");
        return authedCookie != null ? authedCookie : loginPage.cookie();
    }

    private String extractCsrf(String html) {
        Matcher matcher = CSRF_META_PATTERN.matcher(html);
        assertTrue(matcher.find(), "Expected _csrf meta tag in rendered page");
        return matcher.group(1);
    }

    private record SessionAndCsrf(Cookie cookie, String csrfToken) {
    }
}
