package com.javalab.service.seed;

import com.javalab.domain.entity.Topic;
import com.javalab.domain.enums.Difficulty;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.javalab.service.seed.CurriculumSeedHelper.*;

@Component
public class Module4ModernJavaSeed {

    private final CurriculumSeedHelper h;

    public Module4ModernJavaSeed(CurriculumSeedHelper helper) {
        this.h = helper;
    }

    public void seed(Topic collectionsTopic, Topic exceptionsTopic) {
        // 17. Streams and Lambdas
        Topic streams = h.upsertTopic(
                "streams-and-lambdas",
                "Streams, Lambdas & Optional",
                "Modern Java & Quality",
                4, 1,
                "Transform collections declaratively using lambdas, method references, Stream pipelines, Collectors, and safe Optional handling.",
                Difficulty.ADVANCED, 22, collectionsTopic, "coral"
        );

        h.upsertLesson(
                streams,
                "lambdas-and-stream-pipelines",
                "Lambda Expressions & Stream Pipelines",
                1, 12,
                "Compose readable filter-map-collect pipelines and avoid common stream reuse pitfalls.",
                List.of(
                        "Write concise lambdas and method references (Topic::getTitle)",
                        "Chain intermediate operations (filter, map, sorted) with terminal operations (.toList(), .count())",
                        "Know that a Stream can only be consumed once"
                ),
                List.of(
                        section(
                                "Declarative Data Pipelines",
                                List.of(
                                        "Streams let you describe WHAT transformation you want rather than managing loop indices and temporary lists. Intermediate operations like filter and map are lazy — nothing runs until a terminal operation like .toList() or .sum() triggers evaluation."
                                ),
                                "StreamPipelineDemo.java",
                                """
                                List<String> labels = topics.stream()
                                        .filter(t -> t.estimatedMinutes() <= 15)
                                        .map(Topic::title)
                                        .sorted()
                                        .toList();
                                """,
                                "warning",
                                "Remember: streams do NOT mutate the original list, and reusing a consumed Stream throws IllegalStateException."
                        )
                ),
                "When do intermediate Stream operations such as filter() and map() actually execute?",
                null,
                opts("Immediately when .filter() is called", "Lazily, only when a terminal operation like .toList() or .count() runs", "In a separate background thread automatically", "Only at compile time"),
                "B",
                "Intermediate stream stages are lazy; execution begins only when a terminal operation consumes the pipeline."
        );

        h.upsertLesson(
                streams,
                "collectors-and-optional",
                "Collectors, Grouping & Optional Safety",
                2, 10,
                "Aggregate streams into maps with Collectors.groupingBy and handle absent values cleanly with Optional.",
                List.of(
                        "Group and summarize collections using Collectors.groupingBy",
                        "Replace risky optional.get() calls with orElse, orElseThrow, and map",
                        "Know why Optional is ideal for return types but not entity fields"
                ),
                List.of(
                        section(
                                "Safe Optional Chaining",
                                List.of(
                                        "Calling optional.get() without checking throws NoSuchElementException. Prefer optional.map(...).orElse(defaultValue) or optional.orElseThrow(() -> new ResourceNotFoundException(...)) — the exact pattern used throughout Spring Data JPA services."
                                ),
                                "OptionalAndGrouping.java",
                                """
                                Map<Difficulty, Long> countByLevel = topics.stream()
                                        .collect(Collectors.groupingBy(Topic::difficulty, Collectors.counting()));

                                String firstGoal = findGoalByUser(userId)
                                        .map(String::trim)
                                        .orElse("Master Core Java");
                                """
                        )
                ),
                "Which Optional method cleanly provides a fallback value without throwing if the Optional is empty?",
                null,
                opts("get()", "orElse(\"fallback\")", "isPresent()", "unwrap()"),
                "B",
                "orElse returns the wrapped value if present or the supplied fallback when empty, unlike get() which throws on empty."
        );

        h.upsertQuiz(
                streams,
                "quiz-streams-and-lambdas",
                "Streams, Lambdas & Optional Quiz",
                "Test lazy stream pipelines, method references, groupingBy, and Optional safety.",
                Difficulty.ADVANCED, 70, 6,
                List.of(
                        predict("What does this stream pipeline print?",
                                """
                                List<Integer> nums = List.of(1, 2, 3, 4, 5);
                                int sum = nums.stream()
                                        .filter(n -> n % 2 == 0)
                                        .mapToInt(n -> n * 10)
                                        .sum();
                                System.out.println(sum);
                                """,
                                "60", List.of(), "Exact integer sum.",
                                "filter keeps 2 and 4; mapToInt transforms them to 20 and 40; sum() returns 60."),
                        findError("Spot the runtime failure in this Stream code:",
                                """
                                1: Stream<String> s = List.of("a", "b").stream();
                                2: long count = s.count();
                                3: List<String> copy = s.toList();
                                """,
                                opts("Line 1 cannot create a stream from List.of", "Line 3 throws IllegalStateException because stream s was already consumed on line 2", "Line 2 returns int instead of long", "Line 3 must call collect"),
                                "B", "Streams are single-use pipelines. Once count() consumes s, calling toList() on s throws IllegalStateException."),
                        mc("Which expression converts the lambda s -> s.toUpperCase() into a method reference?", null,
                                opts("String.toUpperCase", "String::toUpperCase", "toUpperCase::String", "s::toUpperCase"),
                                "B", "An unbound instance method reference takes the form ClassName::methodName (String::toUpperCase)."),
                        shortAnswer("Which Collectors helper creates a Map<K, List<T>> grouped by a classification function?", null,
                                "Collectors.groupingBy", List.of("groupingBy", "Collectors.groupingBy()"), "Helper method name.",
                                "Collectors.groupingBy groups stream elements into buckets keyed by the classifier function.")
                )
        );

        // 18. Testing Fundamentals
        Topic testing = h.upsertTopic(
                "testing-fundamentals",
                "Testing Fundamentals (JUnit 5)",
                "Modern Java & Quality",
                4, 2,
                "Write reliable unit and integration tests using JUnit 5 assertions, Arrange-Act-Assert structure, @ParameterizedTest, and Mockito.",
                Difficulty.ADVANCED, 18, exceptionsTopic, "gold"
        );

        h.upsertLesson(
                testing,
                "junit5-aaa-and-mockito",
                "JUnit 5 Assertions, AAA & Mockito Isolation",
                1, 18,
                "Structure deterministic tests with Arrange-Act-Assert, assert exceptions cleanly, and isolate dependencies with Mockito.",
                List.of(
                        "Structure every test cleanly around Arrange, Act, Assert",
                        "Verify exception paths with assertThrows",
                        "Isolate business logic from databases using Mockito stubs and verify()"
                ),
                List.of(
                        section(
                                "Arrange-Act-Assert & Exception Assertions",
                                List.of(
                                        "Good unit tests test one behavior clearly without fragile sleep timers or shared mutable state. In JUnit 5, assertEquals(expected, actual) puts the expected value first, and assertThrows verifies both the exception type and message."
                                ),
                                "QuizServiceTest.java",
                                """
                                @Test
                                void submitQuizRejectsEmptyAnswers() {
                                    // Arrange
                                    var request = new QuizSubmissionRequest(Map.of(), 10);

                                    // Act & Assert
                                    var ex = assertThrows(BusinessValidationException.class,
                                            () -> quizService.submitQuizAttempt(1L, 1L, request));
                                    assertTrue(ex.getMessage().contains("answer"));
                                }
                                """
                        ),
                        section(
                                "Mocking Dependencies with Mockito",
                                List.of(
                                        "When testing service rules in isolation, @Mock replaces slow external repositories and when(...).thenReturn(...) defines exact collaborator behavior. Then use @SpringBootTest + MockMvc to verify full HTTP, security, and Flyway integration end to end."
                                ),
                                "MockitoStubbing.java",
                                """
                                when(userRepository.existsByEmailIgnoreCase("ada@javalab.dev")).thenReturn(true);
                                assertThrows(DuplicateResourceException.class, () -> authService.register(req));
                                verify(userRepository, never()).save(any());
                                """
                        )
                ),
                "In JUnit 5, which assertion verifies that executing a lambda throws an expected exception?",
                null,
                opts("assertException(...)", "assertThrows(ExceptionClass.class, () -> ...)", "expectError(...)", "tryFail(...)"),
                "B",
                "JUnit 5 uses assertThrows(ExpectedType.class, executable) and returns the thrown exception so you can assert its message too."
        );

        h.upsertQuiz(
                testing,
                "quiz-testing-fundamentals",
                "Testing Fundamentals (JUnit 5) Quiz",
                "Verify JUnit 5 annotations, assertThrows, parameterized tests, and Mockito verification.",
                Difficulty.ADVANCED, 70, 5,
                List.of(
                        mc("In JUnit 5's assertEquals(expected, actual), which argument comes FIRST?", null,
                                opts("The actual result produced by the code under test", "The expected value", "The failure message", "The test class instance"),
                                "B", "JUnit 5 places expected first and actual second: assertEquals(expected, actual)."),
                        mc("Which Mockito verification asserts that repository.save(...) was NOT called during a failed validation?", null,
                                opts("verify(repository, never()).save(any())", "assertNotSaved(repository)", "mockSkip(repository.save)", "verify(repository, zero())"),
                                "A", "Mockito's never() VerificationMode ensures a side-effect method was called zero times."),
                        findError("Spot the mistake in this JUnit 5 exception test:",
                                """
                                1: @Test
                                2: void rejectsNegativeAge() {
                                3:     assertThrows(IllegalArgumentException.class, new Person(-1));
                                4: }
                                """,
                                opts("Line 1 should be @TestMethod", "Line 3 passes new Person(-1) eagerly instead of an Executable lambda () -> new Person(-1)", "Line 2 must be public", "Line 3 cannot test constructors"),
                                "B", "Passing new Person(-1) directly evaluates it BEFORE assertThrows runs; wrap it in () -> new Person(-1)."),
                        shortAnswer("Which JUnit 5 annotation runs the same test method multiple times with different inputs from @ValueSource or @CsvSource?", null,
                                "@ParameterizedTest", List.of("ParameterizedTest"), "Annotation name.",
                                "@ParameterizedTest executes a test once per input row supplied by @ValueSource, @CsvSource, or @MethodSource.")
                )
        );
    }
}
