package com.javalab.service.seed;

import com.javalab.domain.entity.Topic;
import com.javalab.domain.enums.Difficulty;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.javalab.service.seed.CurriculumSeedHelper.*;

@Component
public class Module3CoreApisSeed {

    private final CurriculumSeedHelper h;

    public Module3CoreApisSeed(CurriculumSeedHelper helper) {
        this.h = helper;
    }

    public record CoreApiTopics(Topic exceptionsTopic, Topic collectionsTopic, Topic genericsTopic) {
    }

    public CoreApiTopics seed(Topic prerequisite) {
        // 13. Exceptions
        Topic exceptions = h.upsertTopic(
                "exceptions",
                "Exception Handling",
                "Core APIs & Collections",
                3, 1,
                "Handle errors gracefully with checked vs unchecked exceptions, try-with-resources, and meaningful custom exceptions.",
                Difficulty.INTERMEDIATE, 18, prerequisite, "coral"
        );

        h.upsertLesson(
                exceptions,
                "checked-vs-unchecked-exceptions",
                "Checked vs Unchecked Exceptions & Best Practices",
                1, 9,
                "Know when to recover, when to throw domain exceptions, and why empty catch blocks hide real bugs.",
                List.of(
                        "Distinguish checked exceptions (IOException) from unchecked RuntimeExceptions",
                        "Order catch blocks from most specific to most general",
                        "Write clear custom domain exceptions without swallowing stack traces"
                ),
                List.of(
                        section(
                                "Checked vs Runtime Exceptions",
                                List.of(
                                        "Checked exceptions (subclasses of Exception, excluding RuntimeException) force callers to either catch or declare throws. Unchecked exceptions (subclasses of RuntimeException, like IllegalArgumentException) represent programming or domain rule violations without cluttering every method signature."
                                ),
                                "ExceptionHandling.java",
                                """
                                public int parseScore(String raw) {
                                    try {
                                        int val = Integer.parseInt(raw);
                                        if (val < 0 || val > 100) {
                                            throw new IllegalArgumentException("Score out of range: " + val);
                                        }
                                        return val;
                                    } catch (NumberFormatException ex) {
                                        throw new IllegalArgumentException("Score must be a whole number", ex);
                                    }
                                }
                                """,
                                "warning",
                                "Never write catch (Exception e) {} with an empty body — always handle, rethrow with context, or log cleanly."
                        )
                ),
                "Which exception category does NullPointerException belong to?",
                null,
                opts("Checked exception", "Unchecked RuntimeException", "Compile-time syntax error", "Error outside Throwable"),
                "B",
                "NullPointerException extends RuntimeException, making it an unchecked exception."
        );

        h.upsertLesson(
                exceptions,
                "try-with-resources-and-finally",
                "try-with-resources & Deterministic Cleanup",
                2, 9,
                "Close files, streams, and database connections automatically using AutoCloseable and try-with-resources.",
                List.of(
                        "Use try-with-resources to guarantee resources close even when exceptions occur",
                        "Understand finally block execution order",
                        "Appreciate why try-with-resources preserves primary exceptions via suppressed exceptions"
                ),
                List.of(
                        section(
                                "Automatic Resource Management",
                                List.of(
                                        "Any class implementing AutoCloseable can be declared inside try (...). Java automatically calls close() in reverse declaration order when the block exits — whether normally or via an exception."
                                ),
                                "TryWithResourcesDemo.java",
                                """
                                try (var reader = Files.newBufferedReader(path)) {
                                    return reader.readLine();
                                } // reader.close() runs automatically here
                                """
                        )
                ),
                "Which interface must a resource implement to be used inside a try (...) resource header?",
                null,
                opts("Serializable", "AutoCloseable", "Runnable", "Cloneable"),
                "B",
                "try-with-resources requires each declared resource to implement java.lang.AutoCloseable (or its subinterface Closeable)."
        );

        h.upsertQuiz(
                exceptions,
                "quiz-exceptions",
                "Exception Handling Quiz",
                "Test try-catch-finally execution, checked vs unchecked rules, and try-with-resources.",
                Difficulty.INTERMEDIATE, 70, 5,
                List.of(
                        predict("What does this snippet print?",
                                """
                                try {
                                    int x = 10 / 0;
                                    System.out.print("A");
                                } catch (ArithmeticException e) {
                                    System.out.print("B");
                                } finally {
                                    System.out.print("C");
                                }
                                """,
                                "BC", List.of(), "Exact printed letters.",
                                "10 / 0 throws ArithmeticException skipping 'A', catch prints 'B', and finally always runs printing 'C'."),
                        findError("Find the compilation error in this multi-catch chain:",
                                """
                                1: try {
                                2:     Integer.parseInt("abc");
                                3: } catch (Exception e) {
                                4:     System.out.println("General");
                                5: } catch (NumberFormatException e) {
                                6:     System.out.println("Number");
                                7: }
                                """,
                                opts("Line 2 cannot throw an exception", "Line 5 is unreachable because broad Exception on line 3 already catches NumberFormatException", "Line 4 needs return", "Line 1 needs a resource"),
                                "B", "Catch blocks must be ordered from most specific subclass to more general superclass."),
                        mc("What happens to an AutoCloseable resource declared in try (var r = open()) when an exception is thrown inside the block?", null,
                                opts("r.close() is skipped", "r.close() still runs automatically before the exception propagates", "A memory leak occurs until GC", "The exception is silently ignored"),
                                "B", "try-with-resources guarantees close() runs deterministically even when the body throws."),
                        shortAnswer("Which interface enables an object to be closed automatically by a try-with-resources statement?", null,
                                "AutoCloseable", List.of("java.lang.AutoCloseable", "Closeable"), "Interface name.",
                                "AutoCloseable defines void close() throws Exception and powers try-with-resources.")
                )
        );

        // 14. Collections Framework
        Topic collections = h.upsertTopic(
                "collections",
                "Collections Framework",
                "Core APIs & Collections",
                3, 2,
                "Choose cleanly between List, Set, and Map implementations, avoid iteration pitfalls, and use Java 21 factory helpers.",
                Difficulty.INTERMEDIATE, 20, exceptions, "gold"
        );

        h.upsertLesson(
                collections,
                "list-set-map-selection",
                "List, Set & Map: Choosing the Right Collection",
                1, 10,
                "Match your access patterns to ArrayList, HashSet/LinkedHashSet, and HashMap.",
                List.of(
                        "Pick List for ordered sequences with duplicates, Set for uniqueness, and Map for key-value lookups",
                        "Use immutable List.of(), Set.of(), and Map.of() factories cleanly",
                        "Use map.getOrDefault and computeIfAbsent to eliminate boilerplate"
                ),
                List.of(
                        section(
                                "The Core Collection Trio",
                                List.of(
                                        "ArrayList gives O(1) indexed reads and preserves insertion order. HashSet stores unique items with O(1) average contains() checks. HashMap maps unique keys to values with O(1) average lookup."
                                ),
                                "CollectionsTrio.java",
                                """
                                List<String> roadmap = List.of("Syntax", "OOP", "Streams");
                                Set<String> tags = new HashSet<>(List.of("java", "java", "spring")); // size 2
                                Map<String, Integer> counts = new HashMap<>();
                                counts.merge("loops", 1, Integer::sum);
                                """
                        )
                ),
                "Which collection guarantees NO duplicate elements and fast O(1) membership tests?",
                null,
                opts("ArrayList", "HashSet", "LinkedList", "ArrayDeque"),
                "B",
                "HashSet enforces uniqueness via equals()/hashCode() and provides O(1) average contains() lookups."
        );

        h.upsertLesson(
                collections,
                "iteration-and-equals-hashcode",
                "Safe Removal & the equals/hashCode Contract",
                2, 10,
                "Avoid ConcurrentModificationException while removing items and keep HashMap keys reliable.",
                List.of(
                        "Remove elements safely with removeIf() or Iterator.remove()",
                        "Understand why modifying a collection inside an enhanced for-each loop fails",
                        "Follow the equals/hashCode contract for custom Map keys and Set elements"
                ),
                List.of(
                        section(
                                "Safe Mutation During Iteration",
                                List.of(
                                        "Calling list.remove(...) inside a for-each loop triggers ConcurrentModificationException because the underlying iterator detects structural modification. Use list.removeIf(item -> ...) instead — it is concise, readable, and safe."
                                ),
                                "SafeRemoval.java",
                                """
                                List<Integer> scores = new ArrayList<>(List.of(45, 82, 60, 91));
                                scores.removeIf(s -> s < 70);
                                System.out.println(scores); // [82, 91]
                                """,
                                "tip",
                                "Whenever a class overrides equals(), it MUST also override hashCode() consistently — or HashMap/HashSet lookups will silently miss."
                        )
                ),
                "What happens if two objects are equal according to equals() but return different hashCode() values?",
                null,
                opts("Compilation fails", "HashSet/HashMap may place them in different buckets and fail to find matches", "ArrayList refuses to store them", "The JVM merges their hash codes automatically"),
                "B",
                "Hash-based collections locate the bucket via hashCode() first; inconsistent hashCode() breaks Set uniqueness and Map lookups."
        );

        h.upsertQuiz(
                collections,
                "quiz-collections",
                "Collections Framework Quiz",
                "Test List/Set/Map behavior, Map helpers, safe removal, and hash contracts.",
                Difficulty.INTERMEDIATE, 70, 5,
                List.of(
                        predict("What does this code print?",
                                """
                                Set<String> items = new HashSet<>();
                                items.add("Java");
                                items.add("Spring");
                                items.add("Java");
                                System.out.println(items.size());
                                """,
                                "2", List.of(), "Number printed.",
                                "Sets ignore duplicate elements, so adding \"Java\" twice leaves size == 2."),
                        findError("Spot the runtime exception in this removal loop:",
                                """
                                1: List<String> names = new ArrayList<>(List.of("Ada", "Bob", "Cal"));
                                2: for (String n : names) {
                                3:     if (n.equals("Bob")) names.remove(n);
                                4: }
                                """,
                                opts("Line 1 creates an immutable list", "Line 3 throws ConcurrentModificationException by calling List.remove during for-each iteration", "Line 2 cannot iterate over ArrayList", "Line 3 compares Strings improperly"),
                                "B", "Mutating a list directly inside an enhanced for-each loop triggers ConcurrentModificationException; use names.removeIf(...) instead."),
                        mc("Which method cleanly returns a fallback value when a key is absent from a Map?", null,
                                opts("map.getOrDefault(key, fallback)", "map.containsKey(fallback)", "map.defaultValue(key)", "map.tryGet(key)"),
                                "A", "Map.getOrDefault(key, defaultValue) avoids null checks when reading optional keys."),
                        shortAnswer("Which List method removes every element matching a Predicate without throwing ConcurrentModificationException?", null,
                                "removeIf", List.of("removeIf()", "list.removeIf"), "Method name.",
                                "Collection.removeIf(Predicate) safely removes matching items using the collection's internal iterator.")
                )
        );

        // 15. Generics
        Topic generics = h.upsertTopic(
                "generics",
                "Generics & Type Safety",
                "Core APIs & Collections",
                3, 3,
                "Write reusable, type-safe APIs using generic types, bounded parameters, and PECS wildcards.",
                Difficulty.INTERMEDIATE, 16, collections, "teal"
        );

        h.upsertLesson(
                generics,
                "generic-types-bounds-and-wildcards",
                "Generic Types, Bounded Parameters & Wildcards",
                1, 16,
                "Catch type bugs at compile time with generics, restrict types with extends bounds, and apply PECS wildcards.",
                List.of(
                        "Eliminate unsafe raw types and manual casts with generic type parameters",
                        "Constrain type parameters using <T extends Comparable<T>>",
                        "Choose ? extends T (producer) vs ? super T (consumer) cleanly"
                ),
                List.of(
                        section(
                                "Compile-Time Type Safety & Bounds",
                                List.of(
                                        "Without generics, a raw List could hold mixed Strings and Integers and crash at runtime with ClassCastException. Parameterized types like List<Lesson> catch mismatches during compilation. Type bounds (<T extends Number>) let generic methods call methods defined on the bound."
                                ),
                                "GenericHelpers.java",
                                """
                                public static <T extends Comparable<T>> T maxOf(T a, T b) {
                                    return a.compareTo(b) >= 0 ? a : b;
                                }

                                public static double sumNumbers(List<? extends Number> nums) {
                                    return nums.stream().mapToDouble(Number::doubleValue).sum();
                                }
                                """,
                                "tip",
                                "Remember PECS: Producer Extends (? extends T when reading items out), Consumer Super (? super T when putting items in)."
                        )
                ),
                "Why is List<Integer> NOT a subtype of List<Number> in Java?",
                null,
                opts("Integer does not extend Number", "Generics are invariant — if it were allowed, you could add a Double into an Integer list", "List cannot hold primitive wrappers", "Number is a final class"),
                "B",
                "Generic container types are invariant to protect type safety; use List<? extends Number> when you only need to read Numbers."
        );

        h.upsertQuiz(
                generics,
                "quiz-generics",
                "Generics & Type Safety Quiz",
                "Check generic invariance, bounded type parameters, and PECS wildcards.",
                Difficulty.INTERMEDIATE, 70, 4,
                List.of(
                        findError("Find the compilation error caused by generic invariance:",
                                """
                                1: List<Integer> ints = List.of(1, 2, 3);
                                2: List<Number> nums = ints;
                                3: System.out.println(nums.size());
                                """,
                                opts("Line 1 cannot use List.of with Integers", "Line 2 fails because List<Integer> is not assignable to invariant List<Number>", "Line 3 cannot call size()", "Line 1 needs new ArrayList<>"),
                                "B", "Even though Integer extends Number, List<Integer> is NOT a List<Number>; you must use List<? extends Number>."),
                        mc("Which wildcard signature follows PECS when a method reads items from a source list?", null,
                                opts("List<? super T>", "List<? extends T>", "List<Object>", "Raw List"),
                                "B", "Producer Extends: a list you read T values from should use ? extends T."),
                        shortAnswer("In Java generics, what are generic type parameters replaced with at runtime due to backward-compatible compilation?", null,
                                "type erasure", List.of("erasure", "Object"), "Two words (e.g. type ...).",
                                "Java compiles generics using type erasure, removing type arguments at runtime and inserting casts where needed.")
                )
        );

        // 16. File Handling
        Topic files = h.upsertTopic(
                "file-handling",
                "File Handling with NIO.2",
                "Core APIs & Collections",
                3, 4,
                "Read and write text files cleanly in Java 21 using Path, Files.readString, Files.writeString, and streaming lines.",
                Difficulty.INTERMEDIATE, 14, exceptions, "coral"
        );

        h.upsertLesson(
                files,
                "path-and-files-nio2",
                "Modern File I/O with Path & java.nio.file.Files",
                1, 14,
                "Replace verbose legacy File/InputStream boilerplate with modern NIO.2 Path and Files utilities.",
                List.of(
                        "Build cross-platform paths using Path.of(...)",
                        "Read and write UTF-8 strings concisely with Files.readString and Files.writeString",
                        "Stream large files line-by-line safely inside try-with-resources"
                ),
                List.of(
                        section(
                                "Concise NIO.2 File Operations",
                                List.of(
                                        "Since Java 11, Files.readString(path) and Files.writeString(path, text) handle UTF-8 encoding and closing automatically for small-to-medium files. For large files, Files.lines(path) returns a lazy Stream<String> that MUST be closed with try-with-resources."
                                ),
                                "FileIoDemo.java",
                                """
                                Path notes = Path.of("data", "study-notes.txt");
                                Files.createDirectories(notes.getParent());
                                Files.writeString(notes, "Day 1: Java NIO.2\\n");
                                String content = Files.readString(notes);

                                try (Stream<String> lines = Files.lines(notes)) {
                                    long count = lines.filter(l -> !l.isBlank()).count();
                                }
                                """,
                                "warning",
                                "Always wrap Files.lines(path) in try-with-resources so the underlying OS file handle is closed promptly."
                        )
                ),
                "Why should Files.lines(path) always be used inside a try-with-resources block?",
                null,
                opts("Otherwise the file is deleted", "It holds an open OS file stream until close() is called", "Files.lines only accepts 1 line without try", "It fails to compile outside try"),
                "B",
                "Files.lines opens an underlying directory/file channel that remains open until the Stream is closed."
        );

        h.upsertQuiz(
                files,
                "quiz-file-handling",
                "File Handling (NIO.2) Quiz",
                "Validate Path creation, Files helpers, and safe file stream resource handling.",
                Difficulty.INTERMEDIATE, 70, 4,
                List.of(
                        mc("Which factory method builds a platform-independent file path in modern Java?", null,
                                opts("Path.of(\"logs\", \"app.log\")", "new StringPath(\"logs/app.log\")", "File.makePath(\"logs\")", "Stream.path(\"logs\")"),
                                "A", "Path.of(...) (introduced in Java 11) builds clean cross-platform Path instances without hardcoded slashes."),
                        mc("Which Files method loads an entire small UTF-8 text file into a String in one call?", null,
                                opts("Files.loadText(path)", "Files.readString(path)", "Files.getContents(path)", "Files.openString(path)"),
                                "B", "Files.readString(Path) reads the whole file as UTF-8 text and closes the stream automatically."),
                        shortAnswer("Which NIO.2 utility class provides static methods like exists, readString, writeString, and copy?", null,
                                "Files", List.of("java.nio.file.Files"), "Single class name.",
                                "java.nio.file.Files provides static helper methods that operate on Path objects.")
                )
        );

        return new CoreApiTopics(exceptions, collections, generics);
    }
}
