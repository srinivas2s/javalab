package com.javalab.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javalab.repository.DsaProblemRepository;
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
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DsaPlaygroundIntegrationTest {

    private static final Pattern CSRF_META_PATTERN =
            Pattern.compile("<meta name=\"_csrf\" content=\"([^\"]+)\"");

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DsaProblemRepository problemRepository;
    @Autowired private UserRepository userRepository;

    private final List<String> createdEmails = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (String email : createdEmails) {
            userRepository.findByEmailIgnoreCase(email).ifPresent(userRepository::delete);
        }
        createdEmails.clear();
    }

    @Test
    void seedsDsaCatalogAndRunsScratchpadAndDsaSubmissionEndToEnd() throws Exception {
        assertEquals(8, problemRepository.count());

        mockMvc.perform(get("/api/playground/problems"))
                .andExpect(status().isUnauthorized());

        String email = "dsa+" + System.nanoTime() + "@javalab.test";
        createdEmails.add(email);

        Cookie regCookie = registerAndLogin(email, "DSA Learner", "StrongPass123!");
        String csrf = csrfFor(regCookie, "/playground");

        // Playground web pages render cleanly in both DSA and Sandbox modes
        mockMvc.perform(get("/playground").cookie(regCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Java 21 &amp; DSA Playground")))
                .andExpect(content().string(containsString("Two Sum")))
                .andExpect(content().string(containsString("sidebar-collapse-btn")))
                .andExpect(content().string(containsString("sidebar-expand-btn")))
                .andExpect(content().string(containsString("playground-focus-btn")))
                .andExpect(content().string(containsString("playground-top-run-btn")));

        mockMvc.perform(get("/playground").param("mode", "sandbox").cookie(regCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Free Sandbox Mode")));

        mockMvc.perform(get("/playground/valid-parentheses").cookie(regCookie))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Valid Parentheses")));

        // Problems API lists all 8 seeded challenges
        MvcResult listRes = mockMvc.perform(get("/api/playground/problems").cookie(regCookie))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode listJson = objectMapper.readTree(listRes.getResponse().getContentAsString());
        assertEquals(8, listJson.path("data").size());

        // Free-form Java scratchpad execution
        String scratchpadPayload = objectMapper.writeValueAsString(Map.of(
                "code", "public class Main { public static void main(String[] args) { System.out.println(6 * 7); } }",
                "stdin", ""
        ));
        mockMvc.perform(post("/api/playground/run")
                        .cookie(regCookie)
                        .header("X-CSRF-TOKEN", csrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(scratchpadPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.stdout").value(containsString("42")));

        // Wrong Two Sum solution fails test cases cleanly
        String wrongSolution = """
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        return new int[]{0, 0};
                    }
                }
                """;
        mockMvc.perform(post("/api/playground/problems/two-sum/submit")
                        .cookie(regCookie)
                        .header("X-CSRF-TOKEN", csrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", wrongSolution))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.allPassed").value(false))
                .andExpect(jsonPath("$.data.status").value("FAILED"));

        // Correct Two Sum solution passes all 4 test cases and logs study activity
        String rightSolution = """
                import java.util.*;
                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        Map<Integer, Integer> seen = new HashMap<>();
                        for (int i = 0; i < nums.length; i++) {
                            int need = target - nums[i];
                            if (seen.containsKey(need)) {
                                return new int[]{seen.get(need), i};
                            }
                            seen.put(nums[i], i);
                        }
                        return new int[]{};
                    }
                }
                """;
        mockMvc.perform(post("/api/playground/problems/two-sum/submit")
                        .cookie(regCookie)
                        .header("X-CSRF-TOKEN", csrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("code", rightSolution))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.allPassed").value(true))
                .andExpect(jsonPath("$.data.status").value("PASSED"))
                .andExpect(jsonPath("$.data.passedTests").value(4))
                .andExpect(jsonPath("$.data.totalTests").value(4));

        // Verify Two Sum now reports SOLVED and real study streak incremented
        mockMvc.perform(get("/api/playground/problems/two-sum").cookie(regCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SOLVED"));

        mockMvc.perform(get("/api/progress").cookie(regCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentStreakDays").value(1));
    }

    private Cookie registerAndLogin(String email, String name, String password) throws Exception {
        MvcResult regPage = mockMvc.perform(get("/register")).andExpect(status().isOk()).andReturn();
        Cookie anon = regPage.getResponse().getCookie("SESSION");
        String regCsrf = extractCsrf(regPage.getResponse().getContentAsString());

        mockMvc.perform(post("/register")
                        .cookie(anon)
                        .param("_csrf", regCsrf)
                        .param("displayName", name)
                        .param("email", email)
                        .param("learningGoal", "Practice DSA")
                        .param("password", password)
                        .param("confirmPassword", password))
                .andExpect(status().is3xxRedirection());

        MvcResult loginPage = mockMvc.perform(get("/login")).andExpect(status().isOk()).andReturn();
        Cookie loginCookie = loginPage.getResponse().getCookie("SESSION");
        String loginCsrf = extractCsrf(loginPage.getResponse().getContentAsString());

        MvcResult loginRes = mockMvc.perform(post("/login")
                        .cookie(loginCookie)
                        .param("_csrf", loginCsrf)
                        .param("email", email)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        Cookie authed = loginRes.getResponse().getCookie("SESSION");
        return authed != null ? authed : loginCookie;
    }

    private String csrfFor(Cookie cookie, String path) throws Exception {
        MvcResult res = mockMvc.perform(get(path).cookie(cookie)).andExpect(status().isOk()).andReturn();
        return extractCsrf(res.getResponse().getContentAsString());
    }

    private String extractCsrf(String html) {
        Matcher m = CSRF_META_PATTERN.matcher(html);
        assertTrue(m.find());
        return m.group(1);
    }
}
