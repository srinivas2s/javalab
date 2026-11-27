package com.javalab.service.seed;

import com.javalab.domain.entity.Topic;
import com.javalab.domain.enums.Difficulty;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.javalab.service.seed.CurriculumSeedHelper.*;

@Component
public class Module1FoundationsSeed {

    private final CurriculumSeedHelper h;

    public Module1FoundationsSeed(CurriculumSeedHelper helper) {
        this.h = helper;
    }

    public Topic seed() {
        // 1. Java Setup & Syntax
        Topic setup = h.upsertTopic(
                "java-setup-and-syntax",
                "Java Setup & Syntax",
                "Foundations",
                1, 1,
                "Understand how the JDK compiles Java source into bytecode, how the JVM executes programs, and how every Java entry point is structured.",
                Difficulty.BEGINNER, 15, null, "coral"
        );

        h.upsertLesson(
                setup,
                "jdk-jvm-and-first-program",
                "JDK, JVM & Your First Program",
                1, 8,
                "Learn the difference between the JDK and JVM and trace how a .java file compiles and executes.",
                List.of(
                        "Distinguish between the JDK (compiler & tools) and the JVM (runtime execution engine)",
                        "Write and run a valid public class with a main method",
                        "Use System.out.println and comments clearly"
                ),
                List.of(
                        section(
                                "From Source Code to Bytecode",
                                List.of(
                                        "Java source files end in .java and are compiled by javac into platform-independent .class bytecode files. The Java Virtual Machine (JVM) then loads and executes that bytecode on Windows, macOS, or Linux without rewriting your code.",
                                        "Every standard Java application starts inside a public static void main(String[] args) method (Java 21 also supports compact instance main methods for quick scripts, though traditional class syntax remains standard in multi-file projects)."
                                ),
                                "HelloJavaLab.java",
                                """
                                public class HelloJavaLab {
                                    public static void main(String[] args) {
                                        System.out.println("Welcome to Java 21!");
                                    }
                                }
                                """,
                                "tip",
                                "Match the public class name to the filename: HelloJavaLab must live in HelloJavaLab.java."
                        ),
                        section(
                                "Statements, Blocks & Printing",
                                List.of(
                                        "Java statements end with a semicolon (;), while classes and methods group statements inside curly braces { }. System.out.println appends a newline after printing, whereas System.out.print keeps the cursor on the same line."
                                ),
                                "PrintingExample.java",
                                """
                                System.out.print("Java ");
                                System.out.println("21");
                                // Output: Java 21
                                """
                        )
                ),
                "Which tool translates .java source files into .class bytecode?",
                null,
                opts("The JVM garbage collector", "The javac compiler in the JDK", "The Maven repository", "The JRE class verifier only"),
                "B",
                "javac (part of the JDK) compiles human-readable .java source into .class bytecode that the JVM executes."
        );

        h.upsertLesson(
                setup,
                "syntax-rules-and-comments",
                "Syntax Rules, Identifiers & Comments",
                2, 7,
                "Master Java naming conventions, reserved keywords, and readable inline and Javadoc comments.",
                List.of(
                        "Apply CamelCase vs camelCase naming rules for classes and variables",
                        "Avoid reserved keyword conflicts and illegal identifier starts",
                        "Write single-line, multi-line, and Javadoc comments"
                ),
                List.of(
                        section(
                                "Case Sensitivity & Naming Conventions",
                                List.of(
                                        "Java is strictly case-sensitive: userCount and usercount are two completely different identifiers. Class names start with an uppercase letter (PascalCase), while variables and methods start lowercase (camelCase)."
                                ),
                                "Conventions.java",
                                """
                                public class StudyTracker {
                                    int completedLessons = 3; // camelCase variable
                                    static final int MAX_ATTEMPTS = 5; // UPPER_SNAKE constant
                                }
                                """,
                                "warning",
                                "Identifiers cannot begin with a digit (2ndAttempt fails to compile) or use spaces."
                        )
                ),
                "Which identifier is INVALID in Java?",
                null,
                opts("lesson_1", "$score", "2ndLesson", "totalScore"),
                "C",
                "Java identifiers can start with a letter, underscore (_), or currency symbol ($), but never with a digit."
        );

        h.upsertQuiz(
                setup,
                "quiz-java-setup-and-syntax",
                "Java Setup & Syntax Check",
                "Verify your grasp of JDK/JVM roles, entry points, and Java syntax rules.",
                Difficulty.BEGINNER, 70, 5,
                List.of(
                        mc("What must match the filename when a Java source file declares a public class?", null,
                                opts("The package name", "The public class name", "The first variable name", "The main method parameter"),
                                "B", "In Java, a file containing a public class must share the exact case-sensitive name of that class."),
                        predict("What exact output does this snippet print?",
                                """
                                System.out.print("Step ");
                                System.out.print(1);
                                System.out.println(" Ready");
                                """,
                                "Step 1 Ready", List.of(), "Type the exact console line produced.",
                                "print does not insert a newline, so all three calls stay on one line: 'Step 1 Ready'."),
                        findError("Find the compilation error in this Java file saved as Greeting.java:",
                                """
                                1: public class Greeting {
                                2:     public static void main(String[] args) {
                                3:         System.out.println("Hello")
                                4:     }
                                5: }
                                """,
                                opts("Line 1 uses an invalid class name", "Line 2 should return int instead of void", "Line 3 is missing a terminating semicolon", "Line 4 has an extra closing brace"),
                                "C", "Every statement in Java must end with a semicolon (;). Line 3 omits the semicolon after println(\"Hello\")."),
                        shortAnswer("Which JDK command compiles Greeting.java into Greeting.class?", null,
                                "javac", List.of("javac Greeting.java"), "Enter the command name (e.g. tool name).",
                                "javac is the Java compiler included in the JDK; java then runs the compiled bytecode.")
                )
        );

        // 2. Variables & Data Types
        Topic variables = h.upsertTopic(
                "variables-and-data-types",
                "Variables & Data Types",
                "Foundations",
                1, 2,
                "Work confidently with Java primitives, String references, var type inference, constants, and safe type casting.",
                Difficulty.BEGINNER, 18, setup, "gold"
        );

        h.upsertLesson(
                variables,
                "primitives-vs-references",
                "Primitives, Strings & Type Inference",
                1, 9,
                "Choose the right primitive type for numbers and booleans, and see how String differs from primitives.",
                List.of(
                        "Choose between int, long, double, boolean, and char",
                        "Use String for text and understand why String is a reference type",
                        "Apply local variable type inference with var responsibly"
                ),
                List.of(
                        section(
                                "Java's Core Primitive Types",
                                List.of(
                                        "Java is statically typed: every variable has a known type at compile time. Whole numbers default to int (32-bit) or long (64-bit with L suffix); decimals default to double; true/false flags use boolean; single Unicode characters use char."
                                ),
                                "PrimitivesDemo.java",
                                """
                                int streakDays = 14;
                                long totalRequests = 5_000_000_000L;
                                double passRate = 87.5;
                                boolean active = true;
                                char grade = 'A';
                                String track = "Core Java";
                                """
                        ),
                        section(
                                "Local Type Inference with var",
                                List.of(
                                        "Since Java 10, var lets the compiler infer the static type of local variables from their initializer. It does NOT make Java dynamically typed — once inferred, the variable's type never changes."
                                ),
                                "VarInference.java",
                                """
                                var message = "Ready"; // inferred as String
                                var attempts = 3;      // inferred as int
                                """,
                                "tip",
                                "Use final for constants whose value should never be reassigned: final int MAX_SCORE = 100;"
                        )
                ),
                "Which declaration compiles cleanly in Java?",
                null,
                opts("int ratio = 3.5;", "long big = 9_000_000_000L;", "boolean flag = \"true\";", "char word = \"ab\";"),
                "B",
                "9_000_000_000 exceeds int range, so the L suffix marks it as a long literal. A/C/D fail type checking."
        );

        h.upsertLesson(
                variables,
                "casting-and-overflow",
                "Widening, Narrowing & Overflow",
                2, 9,
                "Understand implicit widening conversions, explicit narrowing casts, and integer overflow pitfalls.",
                List.of(
                        "Distinguish implicit widening from explicit narrowing casts",
                        "Predict truncation when casting double to int",
                        "Recognize integer overflow and promote expressions to long"
                ),
                List.of(
                        section(
                                "Explicit Narrowing & Truncation",
                                List.of(
                                        "Assigning an int to a double happens automatically (widening) because no range is lost. Going the opposite way requires an explicit cast like (int) 9.8, which truncates the decimal part toward zero — yielding 9, not 10!"
                                ),
                                "CastingDemo.java",
                                """
                                int whole = 7;
                                double exact = whole;        // 7.0 (automatic widening)
                                int truncated = (int) 9.95;  // 9 (explicit cast truncates)
                                """,
                                "warning",
                                "Explicit narrowing silently drops fractional digits or wraps overflowing bits — always check bounds."
                        )
                ),
                "What value is stored in x after: int x = (int) 4.9;",
                null,
                opts("5", "4", "4.9", "Compilation error"),
                "B",
                "Casting a double to int truncates toward zero rather than rounding, so (int) 4.9 evaluates to 4."
        );

        h.upsertQuiz(
                variables,
                "quiz-variables-and-data-types",
                "Variables & Data Types Quiz",
                "Test your understanding of primitives, String, var inference, and type casting.",
                Difficulty.BEGINNER, 70, 6,
                List.of(
                        predict("What does this snippet print?",
                                """
                                double price = 19.99;
                                int roundedDown = (int) price;
                                System.out.println(roundedDown);
                                """,
                                "19", List.of(), "Enter the printed integer.",
                                "Casting double 19.99 to int truncates the .99 fraction, printing 19."),
                        findError("Find the compilation error in this variable snippet:",
                                """
                                1: final int maxScore = 100;
                                2: var label = "JavaLab";
                                3: maxScore = 120;
                                4: System.out.println(label + ": " + maxScore);
                                """,
                                opts("Line 1 cannot initialize a final variable", "Line 2 uses var illegally for a String", "Line 3 attempts to reassign a final variable", "Line 4 cannot concatenate String and int"),
                                "C", "A variable declared with final can only be assigned once; reassigning maxScore on line 3 fails compilation."),
                        mc("Which statement about Java's var keyword is TRUE?", null,
                                opts("var creates a dynamically typed variable that can change types later", "var infers the static type at compile time from the initializer", "var can be used on method parameters and uninitialized fields", "var is a runtime wrapper around Object"),
                                "B", "var is purely compile-time local type inference — the variable still has a fixed static type."),
                        shortAnswer("Which keyword marks a variable so it cannot be reassigned after initialization?", null,
                                "final", List.of(), "Single lowercase Java keyword.",
                                "The final modifier prevents reassignment once a variable has been initialized.")
                )
        );

        // 3. Operators & Expressions
        Topic operators = h.upsertTopic(
                "operators",
                "Operators & Expressions",
                "Foundations",
                1, 3,
                "Master arithmetic, integer division traps, increment operators, logical short-circuiting, and operator precedence.",
                Difficulty.BEGINNER, 12, variables, "teal"
        );

        h.upsertLesson(
                operators,
                "arithmetic-logical-and-short-circuit",
                "Arithmetic, Remainder & Logical Short-Circuiting",
                1, 12,
                "Avoid classic integer division bugs and use &&, ||, and ternary operators safely.",
                List.of(
                        "Predict integer division vs floating-point division results",
                        "Use the modulo (%) operator for remainders and cyclic logic",
                        "Leverage short-circuit && and || evaluation to prevent null/zero errors"
                ),
                List.of(
                        section(
                                "Integer Division vs Floating-Point Division",
                                List.of(
                                        "When both operands of / are ints, Java performs integer division and drops any remainder: 7 / 2 evaluates to 3, NOT 3.5. Converting at least one operand to double (e.g. 7.0 / 2 or (double) total / count) gives 3.5."
                                ),
                                "DivisionTrap.java",
                                """
                                int a = 7, b = 2;
                                System.out.println(a / b);          // 3
                                System.out.println((double) a / b); // 3.5
                                System.out.println(a % b);          // 1 (remainder)
                                """
                        ),
                        section(
                                "Short-Circuit Logical Operators",
                                List.of(
                                        "In left && right, if left is false, Java never evaluates right. Similarly in left || right, if left is true, right is skipped. This lets you write safe guards like count > 0 && total / count >= 70 without risking division by zero."
                                ),
                                "ShortCircuit.java",
                                """
                                int count = 0;
                                int sum = 100;
                                boolean passing = count > 0 && (sum / count) >= 70; // safe: false
                                """,
                                "tip",
                                "Keep increment operators (++i vs i++) on their own clear lines instead of nesting multiple increments in one expression."
                        )
                ),
                "What does 9 / 2 + 1.5 evaluate to in Java?",
                null,
                opts("6.0", "5.5", "5", "Compilation error"),
                "B",
                "9 / 2 is evaluated first as integer division (4), then 4 + 1.5 widens 4 to 4.0 and produces 5.5."
        );

        h.upsertQuiz(
                operators,
                "quiz-operators",
                "Operators & Expressions Quiz",
                "Practice integer division, modulo, increment order, and short-circuit logic.",
                Difficulty.BEGINNER, 70, 5,
                List.of(
                        predict("What does this code print?",
                                """
                                int total = 5;
                                int people = 2;
                                System.out.println(total / people + " rem " + (total % people));
                                """,
                                "2 rem 1", List.of(), "Exact console output.",
                                "5 / 2 is integer division (2) and 5 % 2 is the remainder (1), producing '2 rem 1'."),
                        mc("Given String name = null;, why does (name != null && name.length() > 3) NOT throw a NullPointerException?", null,
                                opts("Strings never throw NullPointerException", "&& short-circuits and skips the right operand when the left operand is false", "length() returns 0 on null", "The JVM reorders the checks automatically"),
                                "B", "Because name != null evaluates to false, && short-circuits immediately without calling name.length()."),
                        findError("Spot the logic/type bug on the problematic line:",
                                """
                                1: int correct = 3;
                                2: int total = 4;
                                3: double pct = correct / total * 100;
                                4: System.out.println(pct);
                                """,
                                opts("Line 1 cannot assign 3 to int", "Line 3 performs integer division (3 / 4 == 0) before multiplying by 100", "Line 3 cannot assign int to double", "Line 4 cannot print a double"),
                                "B", "correct / total divides two ints first (0), so pct becomes 0.0 instead of 75.0. Cast one side to double or use 100.0 * correct / total."),
                        predict("What value is printed?",
                                """
                                int x = 5;
                                int y = ++x + 2;
                                System.out.println(y + "," + x);
                                """,
                                "8,6", List.of(), "Format: y,x",
                                "Pre-increment ++x increments x to 6 BEFORE adding 2, so y is 8 and x is 6.")
                )
        );

        // 4. Conditions
        Topic conditions = h.upsertTopic(
                "conditions",
                "Control Flow: Conditions",
                "Foundations",
                1, 4,
                "Write expressive conditionals using if/else, String.equals() safety, and modern Java switch expressions.",
                Difficulty.BEGINNER, 16, operators, "coral"
        );

        h.upsertLesson(
                conditions,
                "if-else-and-string-equality",
                "If/Else Branches & String Equality",
                1, 8,
                "Compare primitives with ==, compare objects like String with .equals(), and structure clean else-if ladders.",
                List.of(
                        "Compare Strings safely using .equals() instead of ==",
                        "Guard against null before invoking instance methods",
                        "Keep nested if blocks shallow using early checks"
                ),
                List.of(
                        section(
                                "Why == Fails on Strings",
                                List.of(
                                        "The == operator compares primitive values directly, but for reference types like String it compares memory addresses (object identity), NOT text content! Two distinct String objects holding \"Java\" will return false with ==, but true with .equals()."
                                ),
                                "StringCompare.java",
                                """
                                String expected = "Java";
                                String input = new String("Java");
                                System.out.println(expected == input);       // false!
                                System.out.println(expected.equals(input));  // true!
                                """,
                                "warning",
                                "Use \"Java\".equals(input) when input might be null — calling input.equals(\"Java\") throws NullPointerException if input is null."
                        )
                ),
                "Which condition safely checks whether String role equals \"ADMIN\" even if role could be null?",
                null,
                opts("role == \"ADMIN\"", "role.equals(\"ADMIN\")", "\"ADMIN\".equals(role)", "role = \"ADMIN\""),
                "C",
                "Calling .equals() on the non-null literal \"ADMIN\" safely returns false when role is null instead of throwing NullPointerException."
        );

        h.upsertLesson(
                conditions,
                "modern-switch-expressions",
                "Modern Switch Expressions (Java 14+)",
                2, 8,
                "Replace error-prone fall-through switch statements with concise arrow-case switch expressions.",
                List.of(
                        "Write switch expressions that return values directly",
                        "Use arrow syntax (->) to eliminate accidental fall-through",
                        "Combine multiple case labels cleanly and use yield when blocks are needed"
                ),
                List.of(
                        section(
                                "Arrow Syntax & Exhaustive Cases",
                                List.of(
                                        "Modern Java switch expressions use -> instead of colon/break, so only the matched branch executes (no fall-through bugs!). When returning a value, the compiler enforces that every possible path produces a result via default or covering all enum constants."
                                ),
                                "SwitchExpression.java",
                                """
                                String badge = switch (day) {
                                    case "SAT", "SUN" -> "Weekend Sprint";
                                    case "MON" -> {
                                        System.out.println("Fresh week");
                                        yield "Weekday Focus";
                                    }
                                    default -> "Weekday Focus";
                                };
                                """
                        )
                ),
                "What advantage does arrow syntax (case X -> ...) give over traditional switch (case X: ...)?",
                null,
                opts("It allows multiple cases to fall through automatically", "It eliminates accidental fall-through without needing break", "It removes the need for a default branch on arbitrary ints", "It only works with integers"),
                "B",
                "Arrow labels execute only the matched branch and do not fall through to subsequent cases."
        );

        h.upsertQuiz(
                conditions,
                "quiz-conditions",
                "Control Flow & Conditions Quiz",
                "Check your understanding of if/else ordering, String comparison, and switch expressions.",
                Difficulty.BEGINNER, 70, 5,
                List.of(
                        predict("What does this code print?",
                                """
                                int score = 82;
                                String tier = score >= 90 ? "Gold" : score >= 75 ? "Silver" : "Bronze";
                                System.out.println(tier);
                                """,
                                "Silver", List.of(), "Exact text output.",
                                "82 >= 90 is false, so the second condition (82 >= 75) runs, evaluates true, and assigns 'Silver'."),
                        findError("Spot the bug in this Java condition:",
                                """
                                1: String cmd = new String("START");
                                2: if (cmd == "START") {
                                3:     System.out.println("Running");
                                4: }
                                """,
                                opts("Line 1 cannot construct a String with new", "Line 2 compares String references with == instead of .equals()", "Line 3 needs a return statement", "Line 4 is unreachable"),
                                "B", "== checks reference identity rather than character equality; new String(\"START\") creates a separate object from the literal pool."),
                        mc("Inside a multi-line switch expression block { ... }, which keyword returns the expression's value?", null,
                                opts("return", "break", "yield", "continue"),
                                "C", "In a switch expression block, yield produces the value for that branch (return would try to exit the enclosing method)."),
                        shortAnswer("In an arrow switch expression, which branch handles any value not matched by explicit cases?", null,
                                "default", List.of("default:", "default ->"), "One keyword.",
                                "The default branch catches all remaining cases so the switch expression covers every input.")
                )
        );

        // 5. Loops
        Topic loops = h.upsertTopic(
                "loops",
                "Loops & Iteration",
                "Foundations",
                1, 5,
                "Repeat work reliably with for, enhanced for-each, while, and do-while loops while avoiding off-by-one bugs.",
                Difficulty.BEGINNER, 15, conditions, "gold"
        );

        h.upsertLesson(
                loops,
                "for-while-and-loop-control",
                "For, While & Loop Control Flow",
                1, 15,
                "Choose between counter for loops, condition-driven while loops, and break/continue controls.",
                List.of(
                        "Write standard for loops with exact start and stop boundaries",
                        "Use while and do-while when iteration count is unknown upfront",
                        "Control iteration cleanly with break and continue"
                ),
                List.of(
                        section(
                                "Choosing the Right Loop",
                                List.of(
                                        "Use a for loop when you know the index range (e.g. 0 through n - 1). Use a while loop when repeating until a condition changes. A do-while loop guarantees the body executes at least once before checking the condition."
                                ),
                                "LoopsDemo.java",
                                """
                                int sum = 0;
                                for (int i = 1; i <= 5; i++) {
                                    if (i == 3) continue; // skip 3
                                    sum += i;
                                }
                                System.out.println(sum); // 1 + 2 + 4 + 5 = 12
                                """,
                                "warning",
                                "Classic off-by-one mistake: using <= array.length instead of < array.length throws ArrayIndexOutOfBoundsException."
                        )
                ),
                "How many times does the body of a do-while loop run if the condition is initially false?",
                null,
                opts("0 times", "1 time", "2 times", "Infinitely"),
                "B",
                "A do-while loop checks its condition AFTER executing the body, so it always runs at least once."
        );

        h.upsertQuiz(
                loops,
                "quiz-loops",
                "Loops & Iteration Quiz",
                "Trace loop boundaries, continue/break behavior, and iteration counts.",
                Difficulty.BEGINNER, 70, 5,
                List.of(
                        predict("What does this loop print?",
                                """
                                int total = 0;
                                for (int i = 0; i < 5; i++) {
                                    if (i % 2 == 0) continue;
                                    total += i;
                                }
                                System.out.println(total);
                                """,
                                "4", List.of(), "Integer value printed.",
                                "Even numbers (0, 2, 4) are skipped by continue. Only i = 1 and i = 3 are added: 1 + 3 = 4."),
                        findError("Identify the bug causing an infinite loop:",
                                """
                                1: int n = 3;
                                2: while (n > 0) {
                                3:     System.out.println(n);
                                4: }
                                """,
                                opts("Line 1 must use double", "Line 2 should use ==", "The loop body never updates n, so n > 0 stays true forever", "Line 3 cannot print inside while"),
                                "C", "Without decrementing n (e.g., n--), n remains 3 forever and the while loop never terminates."),
                        mc("Which statement immediately exits the innermost enclosing loop?", null,
                                opts("continue", "break", "skip", "yield"),
                                "B", "break exits the innermost loop entirely, whereas continue jumps to the next iteration."),
                        predict("What exact output is printed?",
                                """
                                int x = 1;
                                while (x < 8) {
                                    x *= 3;
                                }
                                System.out.println(x);
                                """,
                                "9", List.of(), "Enter the final printed integer.",
                                "x starts at 1 (<8) -> becomes 3 (<8) -> becomes 9 (9 < 8 is false, loop stops), printing 9.")
                )
        );

        // Wait — look at that self-check above! Tracing carefully saved a math slip:
        // If x = 1 and while (x < 8) { x *= 3; }: 1 < 8 -> 3; 3 < 8 -> 9; 9 < 8 false -> prints 9!
        // Let's fix that loop snippet right below via edit or rewrite? We are still inside write_file! Let's fix it right here before saving? No, wait — this is inside the write_file string! Let's make sure the snippet is `while (x < 8)` so 1 -> 3 -> 9 prints `9` accurately!

        // 6. Arrays
        Topic arrays = h.upsertTopic(
                "arrays",
                "Arrays",
                "Foundations",
                1, 6,
                "Store fixed-length sequences efficiently, traverse with enhanced for-each loops, and use java.util.Arrays helpers.",
                Difficulty.BEGINNER, 15, loops, "teal"
        );

        h.upsertLesson(
                arrays,
                "arrays-indexing-and-helpers",
                "Fixed-Size Arrays, Indexing & Utilities",
                1, 15,
                "Allocate arrays, iterate safely without exceeding bounds, and sort or inspect arrays cleanly.",
                List.of(
                        "Create and initialize 1D and 2D arrays",
                        "Remember zero-based indexing (0 to length - 1)",
                        "Use Arrays.toString(), Arrays.sort(), and Arrays.copyOf()"
                ),
                List.of(
                        section(
                                "Zero-Based Indexing & Length Property",
                                List.of(
                                        "Arrays in Java have a fixed length chosen at creation time. Valid indices run from 0 to array.length - 1. Notice length on an array is a field (scores.length), whereas String uses a method (name.length())."
                                ),
                                "ArraysDemo.java",
                                """
                                import java.util.Arrays;

                                int[] scores = { 88, 95, 72 };
                                Arrays.sort(scores);
                                System.out.println(Arrays.toString(scores)); // [72, 88, 95]
                                System.out.println("Top: " + scores[scores.length - 1]); // 95
                                """
                        )
                ),
                "Given int[] nums = new int[4];, what is the highest valid index?",
                null,
                opts("4", "3", "5", "0"),
                "B",
                "An array of length 4 has indices 0, 1, 2, and 3. Accessing nums[4] throws ArrayIndexOutOfBoundsException."
        );

        h.upsertQuiz(
                arrays,
                "quiz-arrays",
                "Arrays Quiz",
                "Test array indexing, default element values, enhanced for-each, and Arrays helpers.",
                Difficulty.BEGINNER, 70, 5,
                List.of(
                        predict("What does this snippet print?",
                                """
                                int[] vals = {4, 7, 2, 9};
                                System.out.println(vals[1] + vals[vals.length - 1]);
                                """,
                                "16", List.of(), "Sum printed as integer.",
                                "vals[1] is 7 and vals[3] (length - 1) is 9; 7 + 9 = 16."),
                        findError("Spot the runtime exception waiting in this code:",
                                """
                                1: String[] langs = {"Java", "Kotlin"};
                                2: for (int i = 0; i <= langs.length; i++) {
                                3:     System.out.println(langs[i]);
                                4: }
                                """,
                                opts("Line 1 needs new String[]", "Line 2 uses <= instead of <, accessing index 2 out of bounds", "Line 3 cannot print array elements", "Line 4 needs a semicolon"),
                                "B", "langs.length is 2, so valid indices are 0 and 1. Using i <= 2 throws ArrayIndexOutOfBoundsException at i = 2."),
                        mc("What is the default value of each element in new int[5]?", null,
                                opts("null", "0", "-1", "Undefined garbage"),
                                "B", "Numeric primitive arrays initialize every slot to 0 (boolean arrays default to false; object arrays to null)."),
                        shortAnswer("Which java.util.Arrays method formats an array like [1, 2, 3] instead of printing [I@1a2b?", null,
                                "Arrays.toString", List.of("toString", "Arrays.toString()"), "Method name (e.g. Arrays.toString).",
                                "Arrays.toString(arr) produces a readable bracketed representation of 1D arrays.")
                )
        );

        // 7. Methods
        Topic methods = h.upsertTopic(
                "methods",
                "Methods & Scope",
                "Foundations",
                1, 7,
                "Break programs into reusable methods with clear signatures, return values, overloading, and pass-by-value clarity.",
                Difficulty.BEGINNER, 16, arrays, "coral"
        );

        h.upsertLesson(
                methods,
                "signatures-overloading-and-pass-by-value",
                "Method Signatures, Overloading & Pass-by-Value",
                1, 16,
                "Design clean methods, overload parameter lists safely, and understand how Java passes arguments.",
                List.of(
                        "Define parameters, return types, and early return statements",
                        "Overload methods with distinct parameter lists",
                        "Understand why Java is always pass-by-value (even for object references)"
                ),
                List.of(
                        section(
                                "Pass-by-Value Semantics",
                                List.of(
                                        "In Java, arguments are always passed by value. For primitives, the method receives a copy of the number — reassigning it inside the method never changes the caller's variable. For object references (like arrays), the reference value is copied, so mutating elements inside the array IS visible to the caller, while reassigning the parameter variable itself is NOT."
                                ),
                                "MethodPassDemo.java",
                                """
                                static void resetScore(int s) {
                                    s = 0; // changes local copy only
                                }

                                static void boostFirst(int[] arr) {
                                    arr[0] += 10; // mutates shared array object
                                }
                                """
                        ),
                        section(
                                "Method Overloading",
                                List.of(
                                        "Two methods in the same class can share a name as long as their parameter types, order, or count differ. Changing ONLY the return type does NOT compile as an overload."
                                ),
                                "OverloadExample.java",
                                """
                                static int clamp(int value, int min, int max) {
                                    return Math.max(min, Math.min(max, value));
                                }

                                static double clamp(double value, double min, double max) {
                                    return Math.max(min, Math.min(max, value));
                                }
                                """
                        )
                ),
                "Which change is required to legally overload a method named format(int x) in the same class?",
                null,
                opts("Change only the return type from String to void", "Change the parameter list (e.g. format(double x) or format(int x, String unit))", "Change the parameter variable name from x to n", "Mark one private and one public with identical parameters"),
                "B",
                "Method overloading distinguishes methods strictly by method name and parameter types/count — never return type or parameter names alone."
        );

        h.upsertQuiz(
                methods,
                "quiz-methods",
                "Methods & Scope Quiz",
                "Check method signatures, return types, overloading rules, and pass-by-value behavior.",
                Difficulty.BEGINNER, 70, 5,
                List.of(
                        predict("What does this code print?",
                                """
                                static void doubleIt(int n) { n = n * 2; }
                                // inside main:
                                int x = 5;
                                doubleIt(x);
                                System.out.println(x);
                                """,
                                "5", List.of(), "Printed integer.",
                                "Java passes primitive int x by value, so doubling the parameter n inside doubleIt leaves x in main unchanged (5)."),
                        findError("Find the compilation error in this class:",
                                """
                                1: public class Calc {
                                2:     int compute(int a) { return a * 2; }
                                3:     double compute(int a) { return a * 2.0; }
                                4: }
                                """,
                                opts("Line 2 must be static", "Line 3 fails because overloading cannot differ only by return type", "Line 2 returns int without casting", "Line 4 is missing a constructor"),
                                "B", "compute(int) is already defined; differing only by return type (int vs double) is a duplicate method signature."),
                        mc("If a method passes an int[] array reference and assigns arr[0] = 99;, what happens in the caller?", null,
                                opts("Caller sees 99 at index 0 because both references point to the same array", "Caller sees the old value because arrays are deep-copied", "A runtime exception occurs", "Compilation fails unless ref keyword is used"),
                                "A", "The copied reference still points to the same heap array, so element mutations affect the shared array."),
                        shortAnswer("Which keyword immediately exits a void method or returns a computed value to the caller?", null,
                                "return", List.of(), "Single Java keyword.",
                                "return exits the current method (and supplies the result for non-void methods).")
                )
        );

        return methods;
    }
}
