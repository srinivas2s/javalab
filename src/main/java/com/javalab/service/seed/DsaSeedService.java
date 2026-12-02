package com.javalab.service.seed;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javalab.domain.entity.DsaProblem;
import com.javalab.dto.response.DsaExampleDto;
import com.javalab.repository.DsaProblemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(3)
public class DsaSeedService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DsaSeedService.class);

    private static final String HARNESS_HELPERS = """
            static void report(int idx, boolean pass, String input, String expected, String actual) {
                var enc = java.util.Base64.getEncoder();
                System.out.println("__JAVALAB_CASE__|" + idx + "|" + (pass ? "PASS" : "FAIL") + "|"
                        + enc.encodeToString(input.getBytes(java.nio.charset.StandardCharsets.UTF_8)) + "|"
                        + enc.encodeToString(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8)) + "|"
                        + enc.encodeToString(actual.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            }
            """;

    private final DsaProblemRepository problemRepository;
    private final ObjectMapper objectMapper;

    public DsaSeedService(DsaProblemRepository problemRepository, ObjectMapper objectMapper) {
        this.problemRepository = problemRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedTwoSum();
        seedValidParentheses();
        seedValidPalindrome();
        seedBinarySearch();
        seedMergeSorted();
        seedMaxSubArray();
        seedLongestSubstring();
        seedGroupAnagrams();
        log.info("JavaLab DSA challenge catalog verified (8 problems).");
    }

    private void seedTwoSum() {
        upsert(
                "two-sum",
                "Two Sum",
                "Arrays & Hashing",
                "EASY",
                1, 15,
                "Given an integer array nums and an integer target, return indices of the two numbers such that they add up to target. Assume exactly one valid answer exists and do not reuse the same element twice.",
                List.of(
                        new DsaExampleDto("nums = [2, 7, 11, 15], target = 9", "[0, 1]", "nums[0] + nums[1] == 2 + 7 == 9."),
                        new DsaExampleDto("nums = [3, 2, 4], target = 6", "[1, 2]", "nums[1] + nums[2] == 2 + 4 == 6.")
                ),
                "Store each seen number's index in a HashMap<Integer, Integer> and check whether (target - nums[i]) is already in the map for O(n) time.",
                """
                import java.util.*;

                public class Solution {
                    public int[] twoSum(int[] nums, int target) {
                        // Write your O(n) solution using a HashMap
                        return new int[]{};
                    }
                }
                """,
                """
                import java.util.*;
                public class Main {
                """ + HARNESS_HELPERS + """
                    public static void main(String[] args) {
                        Solution sol = new Solution();
                        int[][] inputs = {{2,7,11,15}, {3,2,4}, {3,3}, {-3,4,3,90}};
                        int[] targets = {9, 6, 6, 0};
                        int[][] expected = {{0,1}, {1,2}, {0,1}, {0,2}};
                        for (int i = 0; i < inputs.length; i++) {
                            int[] res = sol.twoSum(inputs[i].clone(), targets[i]);
                            int[] normRes = res == null ? new int[0] : res.clone();
                            Arrays.sort(normRes);
                            boolean ok = Arrays.equals(normRes, expected[i]);
                            report(i + 1, ok,
                                    "nums=" + Arrays.toString(inputs[i]) + ", target=" + targets[i],
                                    Arrays.toString(expected[i]),
                                    Arrays.toString(res));
                        }
                    }
                }
                """
        );
    }

    private void seedValidParentheses() {
        upsert(
                "valid-parentheses",
                "Valid Parentheses",
                "Stack",
                "EASY",
                2, 12,
                "Given a string s containing only '(', ')', '{', '}', '[', and ']', determine whether the input string is valid: every open bracket must be closed by the same type in the correct order.",
                List.of(
                        new DsaExampleDto("s = \"()[]{}\"", "true", "Each bracket closes in valid order."),
                        new DsaExampleDto("s = \"([)]\"", "false", "Closing order mismatches opening order.")
                ),
                "Use ArrayDeque<Character> as a stack. Push expected closing brackets when you see an opener, and pop/compare on each closer.",
                """
                import java.util.*;

                public class Solution {
                    public boolean isValid(String s) {
                        // Use ArrayDeque<Character> as a stack
                        return false;
                    }
                }
                """,
                """
                import java.util.*;
                public class Main {
                """ + HARNESS_HELPERS + """
                    public static void main(String[] args) {
                        Solution sol = new Solution();
                        String[] inputs = {"()[]{}", "(]", "([{}])", "]", ""};
                        boolean[] expected = {true, false, true, false, true};
                        for (int i = 0; i < inputs.length; i++) {
                            boolean actual = sol.isValid(inputs[i]);
                            report(i + 1, actual == expected[i],
                                    "s=\\"" + inputs[i] + "\\"",
                                    String.valueOf(expected[i]),
                                    String.valueOf(actual));
                        }
                    }
                }
                """
        );
    }

    private void seedValidPalindrome() {
        upsert(
                "valid-palindrome",
                "Valid Palindrome",
                "Two Pointers",
                "EASY",
                3, 10,
                "A phrase is a palindrome if, after converting all uppercase letters to lowercase and removing all non-alphanumeric characters, it reads the same forward and backward. Return true if s is a palindrome, false otherwise.",
                List.of(
                        new DsaExampleDto("s = \"A man, a plan, a canal: Panama\"", "true", "\"amanaplanacanalpanama\" is a palindrome."),
                        new DsaExampleDto("s = \"race a car\"", "false", "\"raceacar\" is not a palindrome.")
                ),
                "Place left = 0 and right = s.length() - 1. Skip characters where !Character.isLetterOrDigit(c) and compare Character.toLowerCase.",
                """
                public class Solution {
                    public boolean isPalindrome(String s) {
                        // Two pointers from both ends
                        return false;
                    }
                }
                """,
                """
                public class Main {
                """ + HARNESS_HELPERS + """
                    public static void main(String[] args) {
                        Solution sol = new Solution();
                        String[] inputs = {"A man, a plan, a canal: Panama", "race a car", " ", "0P"};
                        boolean[] expected = {true, false, true, false};
                        for (int i = 0; i < inputs.length; i++) {
                            boolean actual = sol.isPalindrome(inputs[i]);
                            report(i + 1, actual == expected[i],
                                    "s=\\"" + inputs[i] + "\\"",
                                    String.valueOf(expected[i]),
                                    String.valueOf(actual));
                        }
                    }
                }
                """
        );
    }

    private void seedBinarySearch() {
        upsert(
                "binary-search",
                "Binary Search",
                "Binary Search",
                "EASY",
                4, 10,
                "Given an array of integers nums sorted in ascending order and an integer target, write an O(log n) algorithm to find target. Return its index if found, otherwise return -1.",
                List.of(
                        new DsaExampleDto("nums = [-1,0,3,5,9,12], target = 9", "4", "9 appears at index 4."),
                        new DsaExampleDto("nums = [-1,0,3,5,9,12], target = 2", "-1", "2 is not present.")
                ),
                "Compute mid safely with left + (right - left) / 2 to avoid integer overflow.",
                """
                public class Solution {
                    public int search(int[] nums, int target) {
                        // Binary search in O(log n)
                        return -1;
                    }
                }
                """,
                """
                import java.util.*;
                public class Main {
                """ + HARNESS_HELPERS + """
                    public static void main(String[] args) {
                        Solution sol = new Solution();
                        int[][] arrays = {{-1,0,3,5,9,12}, {-1,0,3,5,9,12}, {5}, {1,3,5,7}};
                        int[] targets = {9, 2, 5, 7};
                        int[] expected = {4, -1, 0, 3};
                        for (int i = 0; i < arrays.length; i++) {
                            int actual = sol.search(arrays[i], targets[i]);
                            report(i + 1, actual == expected[i],
                                    "nums=" + Arrays.toString(arrays[i]) + ", target=" + targets[i],
                                    String.valueOf(expected[i]),
                                    String.valueOf(actual));
                        }
                    }
                }
                """
        );
    }

    private void seedMergeSorted() {
        upsert(
                "merge-two-sorted-arrays",
                "Merge Two Sorted Arrays",
                "Two Pointers",
                "EASY",
                5, 12,
                "Given two sorted integer arrays a and b in non-decreasing order, merge them into a single sorted integer array in O(a.length + b.length) time.",
                List.of(
                        new DsaExampleDto("a = [1, 3, 5], b = [2, 4, 6]", "[1, 2, 3, 4, 5, 6]", "Interleaves both sorted arrays."),
                        new DsaExampleDto("a = [], b = [1, 2]", "[1, 2]", "Handles empty inputs cleanly.")
                ),
                "Maintain pointers i and j for a and b, always picking the smaller element until one array is exhausted, then copy leftovers.",
                """
                public class Solution {
                    public int[] mergeSorted(int[] a, int[] b) {
                        // Two-pointer merge in O(n + m)
                        return new int[0];
                    }
                }
                """,
                """
                import java.util.*;
                public class Main {
                """ + HARNESS_HELPERS + """
                    public static void main(String[] args) {
                        Solution sol = new Solution();
                        int[][] a = {{1,3,5}, {}, {-5,0,2}};
                        int[][] b = {{2,4,6}, {1,2}, {-3,2,8}};
                        int[][] expected = {{1,2,3,4,5,6}, {1,2}, {-5,-3,0,2,2,8}};
                        for (int i = 0; i < a.length; i++) {
                            int[] actual = sol.mergeSorted(a[i], b[i]);
                            boolean ok = Arrays.equals(actual, expected[i]);
                            report(i + 1, ok,
                                    "a=" + Arrays.toString(a[i]) + ", b=" + Arrays.toString(b[i]),
                                    Arrays.toString(expected[i]),
                                    Arrays.toString(actual));
                        }
                    }
                }
                """
        );
    }

    private void seedMaxSubArray() {
        upsert(
                "maximum-subarray",
                "Maximum Subarray (Kadane's)",
                "Dynamic Programming",
                "MEDIUM",
                6, 15,
                "Given an integer array nums (at least 1 element), find the contiguous non-empty subarray with the largest sum and return its sum.",
                List.of(
                        new DsaExampleDto("nums = [-2,1,-3,4,-1,2,1,-5,4]", "6", "Subarray [4,-1,2,1] has sum 6."),
                        new DsaExampleDto("nums = [-4,-2,-9]", "-2", "Handles all-negative arrays by picking [-2].")
                ),
                "Track currentSum = Math.max(nums[i], currentSum + nums[i]) and bestSum = Math.max(bestSum, currentSum), starting both at nums[0].",
                """
                public class Solution {
                    public int maxSubArray(int[] nums) {
                        // Implement Kadane's algorithm in O(n)
                        return 0;
                    }
                }
                """,
                """
                import java.util.*;
                public class Main {
                """ + HARNESS_HELPERS + """
                    public static void main(String[] args) {
                        Solution sol = new Solution();
                        int[][] inputs = {{-2,1,-3,4,-1,2,1,-5,4}, {1}, {5,4,-1,7,8}, {-4,-2,-9}};
                        int[] expected = {6, 1, 23, -2};
                        for (int i = 0; i < inputs.length; i++) {
                            int actual = sol.maxSubArray(inputs[i]);
                            report(i + 1, actual == expected[i],
                                    "nums=" + Arrays.toString(inputs[i]),
                                    String.valueOf(expected[i]),
                                    String.valueOf(actual));
                        }
                    }
                }
                """
        );
    }

    private void seedLongestSubstring() {
        upsert(
                "longest-unique-substring",
                "Longest Substring Without Repeating Characters",
                "Sliding Window",
                "MEDIUM",
                7, 18,
                "Given a string s, find the length of the longest contiguous substring without any repeating characters.",
                List.of(
                        new DsaExampleDto("s = \"abcabcbb\"", "3", "Longest unique substring is \"abc\" (length 3)."),
                        new DsaExampleDto("s = \"pwwkew\"", "3", "Longest unique substring is \"wke\" (length 3).")
                ),
                "Expand right pointer over s while tracking active characters in a Set or last-seen Map; shrink left when a duplicate enters the window.",
                """
                import java.util.*;

                public class Solution {
                    public int lengthOfLongestSubstring(String s) {
                        // Sliding window in O(n)
                        return 0;
                    }
                }
                """,
                """
                public class Main {
                """ + HARNESS_HELPERS + """
                    public static void main(String[] args) {
                        Solution sol = new Solution();
                        String[] inputs = {"abcabcbb", "bbbbb", "pwwkew", "", "dvdf"};
                        int[] expected = {3, 1, 3, 0, 3};
                        for (int i = 0; i < inputs.length; i++) {
                            int actual = sol.lengthOfLongestSubstring(inputs[i]);
                            report(i + 1, actual == expected[i],
                                    "s=\\"" + inputs[i] + "\\"",
                                    String.valueOf(expected[i]),
                                    String.valueOf(actual));
                        }
                    }
                }
                """
        );
    }

    private void seedGroupAnagrams() {
        upsert(
                "group-anagrams",
                "Group Anagrams",
                "Arrays & Hashing",
                "MEDIUM",
                8, 20,
                "Given an array of strings strs, group the anagrams together. You may return the groups in any order.",
                List.of(
                        new DsaExampleDto("strs = [\"eat\",\"tea\",\"tan\",\"ate\",\"nat\",\"bat\"]", "[[\"bat\"],[\"nat\",\"tan\"],[\"ate\",\"eat\",\"tea\"]]", "Words sharing the exact same character counts belong together."),
                        new DsaExampleDto("strs = [\"\"]", "[[\"\"]]", "Single empty string forms one group.")
                ),
                "Sort each word's char[] to create a canonical key, then use map.computeIfAbsent(key, k -> new ArrayList<>()).add(word).",
                """
                import java.util.*;

                public class Solution {
                    public List<List<String>> groupAnagrams(String[] strs) {
                        // Group strings by canonical sorted characters
                        return List.of();
                    }
                }
                """,
                """
                import java.util.*;
                public class Main {
                """ + HARNESS_HELPERS + """
                    static List<List<String>> normalize(List<List<String>> groups) {
                        if (groups == null) return List.of();
                        List<List<String>> out = new ArrayList<>();
                        for (List<String> g : groups) {
                            List<String> copy = new ArrayList<>(g);
                            Collections.sort(copy);
                            out.add(copy);
                        }
                        out.sort(Comparator.comparing(Object::toString));
                        return out;
                    }
                    public static void main(String[] args) {
                        Solution sol = new Solution();
                        String[][] inputs = {
                                {"eat","tea","tan","ate","nat","bat"},
                                {""},
                                {"a"}
                        };
                        List<List<List<String>>> expected = List.of(
                                List.of(List.of("ate","eat","tea"), List.of("bat"), List.of("nat","tan")),
                                List.of(List.of("")),
                                List.of(List.of("a"))
                        );
                        for (int i = 0; i < inputs.length; i++) {
                            List<List<String>> actualNorm = normalize(sol.groupAnagrams(inputs[i]));
                            List<List<String>> expNorm = normalize(expected.get(i));
                            report(i + 1, actualNorm.equals(expNorm),
                                    "strs=" + Arrays.toString(inputs[i]),
                                    expNorm.toString(),
                                    actualNorm.toString());
                        }
                    }
                }
                """
        );
    }

    private void upsert(
            String slug,
            String title,
            String category,
            String difficulty,
            int sortOrder,
            int estimatedMinutes,
            String description,
            List<DsaExampleDto> examples,
            String hintText,
            String starterCode,
            String testHarnessCode) {

        DsaProblem problem = problemRepository.findBySlug(slug).orElseGet(DsaProblem::new);
        problem.setSlug(slug);
        problem.setTitle(title);
        problem.setCategory(category);
        problem.setDifficulty(difficulty);
        problem.setSortOrder(sortOrder);
        problem.setEstimatedMinutes(estimatedMinutes);
        problem.setDescription(description);
        problem.setExamplesJson(toJson(examples));
        problem.setHintText(hintText);
        problem.setStarterCode(starterCode.stripTrailing());
        problem.setTestHarnessCode(testHarnessCode.stripTrailing());
        problemRepository.save(problem);
    }

    private String toJson(List<DsaExampleDto> examples) {
        try {
            return objectMapper.writeValueAsString(examples);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize DSA examples", ex);
        }
    }
}
