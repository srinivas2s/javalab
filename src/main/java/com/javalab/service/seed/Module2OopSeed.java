package com.javalab.service.seed;

import com.javalab.domain.entity.Topic;
import com.javalab.domain.enums.Difficulty;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.javalab.service.seed.CurriculumSeedHelper.*;

@Component
public class Module2OopSeed {

    private final CurriculumSeedHelper h;

    public Module2OopSeed(CurriculumSeedHelper helper) {
        this.h = helper;
    }

    public Topic seed(Topic prerequisite) {
        // 8. Classes & Objects
        Topic classes = h.upsertTopic(
                "classes-and-objects",
                "Classes & Objects",
                "Object-Oriented Java",
                2, 1,
                "Model domain concepts with classes, constructors, this references, static vs instance members, and toString().",
                Difficulty.INTERMEDIATE, 18, prerequisite, "coral"
        );

        h.upsertLesson(
                classes,
                "blueprints-constructors-and-this",
                "Blueprints, Constructors & the this Reference",
                1, 10,
                "Create objects with constructors, resolve field shadowing with this, and distinguish instance state from static members.",
                List.of(
                        "Separate class blueprints from heap object instances",
                        "Initialize valid object state inside constructors",
                        "Use this to distinguish fields from constructor parameters"
                ),
                List.of(
                        section(
                                "Constructors & Object State",
                                List.of(
                                        "A class defines the structure and behavior; new creates an independent instance on the heap. Defining an explicit constructor suppresses Java's automatic no-arg constructor unless you declare one yourself."
                                ),
                                "CourseCard.java",
                                """
                                public class CourseCard {
                                    private final String title;
                                    private int progress;

                                    public CourseCard(String title) {
                                        this.title = title;
                                        this.progress = 0;
                                    }

                                    public void completeLesson(int delta) {
                                        this.progress = Math.min(100, this.progress + delta);
                                    }
                                }
                                """
                        )
                ),
                "What happens if you define public User(String name) in a class without writing public User()?",
                null,
                opts("Java still generates a hidden no-arg constructor automatically", "new User() no longer compiles unless you explicitly define User()", "The class becomes abstract", "All fields become static"),
                "B",
                "Java only generates a default no-arg constructor when a class declares NO constructors at all."
        );

        h.upsertLesson(
                classes,
                "static-vs-instance-and-tostring",
                "Static Members & Meaningful toString()",
                2, 8,
                "Know when a field or method belongs to the class (static) versus each object instance.",
                List.of(
                        "Contrast class-level static fields/methods with instance members",
                        "Understand why static methods cannot access instance fields directly",
                        "Override toString() for readable logging and debugging"
                ),
                List.of(
                        section(
                                "Instance vs Static Scope",
                                List.of(
                                        "A static field is shared across all instances of the class (like a counter or constant), and a static method runs without needing an object instance. Because no 'this' instance exists inside a static method, it cannot directly reference non-static fields."
                                ),
                                "LessonCounter.java",
                                """
                                public class LessonItem {
                                    private static int totalCreated = 0;
                                    private final String name;

                                    public LessonItem(String name) {
                                        this.name = name;
                                        totalCreated++;
                                    }

                                    public static int getTotalCreated() {
                                        return totalCreated;
                                    }

                                    @Override
                                    public String toString() {
                                        return "LessonItem[" + name + "]";
                                    }
                                }
                                """
                        )
                ),
                "Why can a static method NOT access a non-static field directly?",
                null,
                opts("Static methods run at compile time", "Static methods have no 'this' object instance attached to them", "Non-static fields are always private", "Java forbids reading fields inside methods"),
                "B",
                "Static methods belong to the class itself rather than a specific instance, so there is no 'this' reference."
        );

        h.upsertQuiz(
                classes,
                "quiz-classes-and-objects",
                "Classes & Objects Quiz",
                "Validate constructors, this references, static vs instance rules, and object creation.",
                Difficulty.INTERMEDIATE, 70, 5,
                List.of(
                        predict("What does this program print?",
                                """
                                class Counter {
                                    static int shared = 0;
                                    int own = 0;
                                    Counter() { shared++; own++; }
                                }
                                Counter a = new Counter();
                                Counter b = new Counter();
                                System.out.println(Counter.shared + ":" + b.own);
                                """,
                                "2:1", List.of(), "Format: shared:own",
                                "shared is static and incremented by both constructors (2), while each Counter gets its own 'own' field (1)."),
                        findError("Find the compilation error in this class:",
                                """
                                1: public class Box {
                                2:     private int size;
                                3:     public static int readSize() {
                                4:         return size;
                                5:     }
                                6: }
                                """,
                                opts("Line 2 cannot use private", "Line 4 accesses non-static field size from static method readSize()", "Line 3 must return void", "Line 1 needs a constructor"),
                                "B", "readSize() is static and cannot read instance field size without a Box instance."),
                        mc("If you write public Topic(String slug) { ... } and no other constructor, what does new Topic() do?", null,
                                opts("Calls a compiler-generated default constructor", "Fails to compile because no zero-arg constructor exists", "Sets slug to empty string", "Creates a null reference"),
                                "B", "Declaring any constructor prevents the compiler from synthesizing a default no-arg constructor."),
                        shortAnswer("Which keyword refers to the current object instance inside a constructor or instance method?", null,
                                "this", List.of(), "Single Java keyword.",
                                "The this keyword references the current object instance.")
                )
        );

        // 9. Encapsulation & Immutability
        Topic encapsulation = h.upsertTopic(
                "encapsulation",
                "Encapsulation & Immutability",
                "Object-Oriented Java",
                2, 2,
                "Protect object invariants with private fields, defensive copying, validated updates, and Java records.",
                Difficulty.INTERMEDIATE, 16, classes, "gold"
        );

        h.upsertLesson(
                encapsulation,
                "invariants-defensive-copies-and-records",
                "Protecting Invariants & Java 21 Records",
                1, 16,
                "Hide mutable internals, enforce domain rules in constructors/setters, and model immutable data with records.",
                List.of(
                        "Prevent invalid object state by guarding private fields",
                        "Avoid leaking mutable lists or arrays through getters (defensive copying)",
                        "Use Java record classes for concise immutable data carriers"
                ),
                List.of(
                        section(
                                "Why Private Fields Alone Aren't Enough",
                                List.of(
                                        "Making a field private blocks direct mutation, yet returning a mutable List directly from getTags() still lets callers mutate your internal list! Returning List.copyOf(tags) keeps your invariants intact."
                                ),
                                "ImmutableQuizCard.java",
                                """
                                public record TopicBadge(String title, int minutes) {
                                    public TopicBadge {
                                        if (minutes <= 0) {
                                            throw new IllegalArgumentException("Minutes must be positive");
                                        }
                                    }
                                }
                                """,
                                "tip",
                                "Java records automatically generate private final fields, canonical constructor, accessors, equals(), hashCode(), and toString()."
                        )
                ),
                "Which benefit do Java record classes provide automatically?",
                null,
                opts("Mutable setters for every component", "Shallow final fields, accessors, equals, hashCode, and toString", "Automatic database persistence", "Multiple class inheritance"),
                "B",
                "Records model transparent immutable data carriers with final fields, accessors, and structural equals/hashCode/toString."
        );

        h.upsertQuiz(
                encapsulation,
                "quiz-encapsulation",
                "Encapsulation & Records Quiz",
                "Verify data hiding, defensive copying, and Java record rules.",
                Difficulty.INTERMEDIATE, 70, 5,
                List.of(
                        mc("How can a getter prevent callers from mutating an internal List<String> tags field?", null,
                                opts("Declare the getter static", "Return List.copyOf(tags) or Collections.unmodifiableList", "Mark the getter synchronized", "Rename the field to public"),
                                "B", "Returning an unmodifiable copy stops external code from calling .add() or .clear() on the internal list."),
                        findError("Spot the compilation error in this Java record:",
                                """
                                1: public record Score(int points) {
                                2:     public void addPoint() {
                                3:         this.points += 1;
                                4:     }
                                5: }
                                """,
                                opts("Line 1 cannot have an int component", "Line 2 cannot declare methods on a record", "Line 3 attempts to reassign the implicitly final record component points", "Line 4 needs a return statement"),
                                "C", "Record components are implicitly final, so they cannot be mutated after construction."),
                        mc("Where should validation like 'price must not be negative' live in a well-encapsulated class?", null,
                                opts("Only in HTML templates", "Inside the constructor and mutator methods", "Only in a comment", "In a separate unrelated class"),
                                "B", "Enforcing invariants inside constructors and mutators guarantees an object can never enter an invalid state."),
                        shortAnswer("Which Java keyword declares an immutable transparent data-carrier class introduced in Java 16+?", null,
                                "record", List.of(), "Single lowercase keyword.",
                                "The record keyword defines an immutable data carrier with automatic accessors, equals, hashCode, and toString.")
                )
        );

        // 10. Inheritance
        Topic inheritance = h.upsertTopic(
                "inheritance",
                "Inheritance",
                "Object-Oriented Java",
                2, 3,
                "Reuse and specialize behavior cleanly with extends, super(...), @Override, and final guards.",
                Difficulty.INTERMEDIATE, 16, encapsulation, "teal"
        );

        h.upsertLesson(
                inheritance,
                "extends-super-and-override",
                "Extending Classes, super() & @Override",
                1, 16,
                "Build clean class hierarchies, chain superclass constructors, and prefer composition when 'is-a' does not hold.",
                List.of(
                        "Use extends for true 'is-a' relationships",
                        "Chain superclass initialization via super(...)",
                        "Catch signature typos with @Override and know when to use final or composition"
                ),
                List.of(
                        section(
                                "Constructor Chaining & @Override",
                                List.of(
                                        "Every subclass constructor must invoke a superclass constructor first — either explicitly via super(...) or implicitly calling super(). Always annotate overridden methods with @Override so the compiler catches parameter or spelling mistakes immediately."
                                ),
                                "InheritanceDemo.java",
                                """
                                public class ExerciseBase {
                                    private final String title;
                                    public ExerciseBase(String title) { this.title = title; }
                                    public String summary() { return title; }
                                }

                                public class TimedExercise extends ExerciseBase {
                                    private final int seconds;
                                    public TimedExercise(String title, int seconds) {
                                        super(title);
                                        this.seconds = seconds;
                                    }
                                    @Override
                                    public String summary() { return super.summary() + " (" + seconds + "s)"; }
                                }
                                """
                        )
                ),
                "Why should you always annotate overridden subclass methods with @Override?",
                null,
                opts("It speeds up runtime dispatch by 10x", "The compiler verifies that the method actually matches a superclass/interface signature", "It makes the method private", "It prevents subclasses from overriding it"),
                "B",
                "@Override tells the compiler to fail fast if you misspell the method name or get parameter types slightly wrong."
        );

        h.upsertQuiz(
                inheritance,
                "quiz-inheritance",
                "Inheritance Quiz",
                "Check extends, super() constructor chaining, @Override, and final modifiers.",
                Difficulty.INTERMEDIATE, 70, 5,
                List.of(
                        predict("What does this hierarchy print?",
                                """
                                class A { A() { System.out.print("A"); } }
                                class B extends A { B() { System.out.print("B"); } }
                                new B();
                                """,
                                "AB", List.of(), "Exact printed letters.",
                                "B's constructor implicitly calls super() first, running A() ('A') before B()'s body ('B')."),
                        findError("Find the compilation error:",
                                """
                                1: public final class Lock {}
                                2: public class SmartLock extends Lock {
                                3: }
                                """,
                                opts("Line 1 cannot have an empty class", "Line 2 cannot extend Lock because Lock is declared final", "Line 2 needs a constructor", "Line 3 is missing main"),
                                "B", "Marking a class final forbids creating any subclasses of it."),
                        mc("In Java, how many classes can a single class directly extend with 'extends'?", null,
                                opts("Unlimited classes", "Up to two classes", "At most one class (single class inheritance)", "Zero unless abstract"),
                                "C", "Java supports single inheritance for classes (a class can implement multiple interfaces, but extend at most one class)."),
                        shortAnswer("Which keyword calls a constructor or overridden method defined in the immediate parent class?", null,
                                "super", List.of(), "Single lowercase keyword.",
                                "super invokes the parent class constructor or parent implementation of an overridden method.")
                )
        );

        // 11. Polymorphism
        Topic polymorphism = h.upsertTopic(
                "polymorphism",
                "Polymorphism & Dynamic Dispatch",
                "Object-Oriented Java",
                2, 4,
                "Write flexible code against supertypes using runtime method dispatch and Java 21 pattern matching for instanceof.",
                Difficulty.INTERMEDIATE, 16, inheritance, "coral"
        );

        h.upsertLesson(
                polymorphism,
                "dynamic-dispatch-and-pattern-matching",
                "Dynamic Dispatch & Pattern Matching",
                1, 16,
                "Understand compile-time reference types vs runtime object types, plus modern Java instanceof pattern variables.",
                List.of(
                        "Distinguish reference type (compile time) from runtime object type",
                        "Trace dynamic method dispatch across overridden methods",
                        "Use Java 16+/21 instanceof pattern matching cleanly without redundant casts"
                ),
                List.of(
                        section(
                                "Runtime Method Resolution",
                                List.of(
                                        "When you hold a variable of type Shape s = new Circle();, the compiler checks which methods exist on Shape, while the JVM invokes Circle's overridden implementation at runtime. That is dynamic dispatch."
                                ),
                                "DispatchDemo.java",
                                """
                                Shape s = new Circle(5.0);
                                System.out.println(s.area()); // Calls Circle.area() at runtime!

                                if (s instanceof Circle c) {
                                    System.out.println("Radius: " + c.radius());
                                }
                                """
                        )
                ),
                "Given Animal a = new Dog(); where both define speak(), which speak() runs at runtime?",
                null,
                opts("Animal.speak()", "Dog.speak()", "Both run in order", "Compilation error"),
                "B",
                "Overridden instance methods are resolved at runtime based on the actual object type (Dog), not the variable's declared type."
        );

        h.upsertQuiz(
                polymorphism,
                "quiz-polymorphism",
                "Polymorphism & Dispatch Quiz",
                "Test dynamic dispatch, upcasting, and Java instanceof pattern matching.",
                Difficulty.INTERMEDIATE, 70, 5,
                List.of(
                        predict("What does this code print?",
                                """
                                class Base { String label() { return "Base"; } }
                                class Sub extends Base { @Override String label() { return "Sub"; } }
                                Base item = new Sub();
                                System.out.println(item.label());
                                """,
                                "Sub", List.of(), "Exact text output.",
                                "Even though item is typed as Base, the runtime object is Sub, so dynamic dispatch calls Sub.label()."),
                        mc("What does if (obj instanceof String s && !s.isEmpty()) eliminate?", null,
                                opts("Null checks for obj", "The need for an explicit manual (String) obj cast inside the branch", "Runtime polymorphism", "String immutability"),
                                "B", "Pattern matching for instanceof binds s directly as a String when obj is a non-null String."),
                        findError("Find the compilation error in this upcasting/method call snippet:",
                                """
                                1: class Parent { void greet() {} }
                                2: class Child extends Parent { void play() {} }
                                3: Parent p = new Child();
                                4: p.play();
                                """,
                                opts("Line 3 cannot assign Child to Parent", "Line 4 fails to compile because Parent does not declare play()", "Line 2 cannot define play()", "Line 1 needs public"),
                                "B", "Compile-time method lookup checks the reference type (Parent), which has greet() but not play()."),
                        shortAnswer("What OOP mechanism selects the overridden method implementation based on the runtime object rather than the variable's static type?", null,
                                "dynamic dispatch", List.of("polymorphism", "runtime polymorphism", "late binding", "dynamic binding"),
                                "Two words (or polymorphism).",
                                "Dynamic dispatch (runtime polymorphism) resolves overridden methods using the actual runtime class.")
                )
        );

        // 12. Interfaces
        Topic interfaces = h.upsertTopic(
                "interfaces",
                "Interfaces & Contracts",
                "Object-Oriented Java",
                2, 5,
                "Decouple components using interface contracts, default methods, Comparable<T>, and functional interfaces.",
                Difficulty.INTERMEDIATE, 16, polymorphism, "gold"
        );

        h.upsertLesson(
                interfaces,
                "contracts-default-methods-and-functional-interfaces",
                "Contracts, Default Methods & Functional Interfaces",
                1, 16,
                "Design behavior contracts that classes implement, sort domain objects with Comparable, and recognize SAM interfaces.",
                List.of(
                        "Define and implement multiple interfaces cleanly",
                        "Use default methods for backward-compatible interface evolution",
                        "Recognize @FunctionalInterface (Single Abstract Method) contracts"
                ),
                List.of(
                        section(
                                "Programming to an Interface",
                                List.of(
                                        "Spring Boot and the Java standard library rely heavily on interfaces like List, Repository, and PasswordEncoder. Depending on an interface lets you swap implementations (e.g. a real database vs an in-memory fake in tests) without rewriting callers."
                                ),
                                "Scorable.java",
                                """
                                @FunctionalInterface
                                public interface GradingRule {
                                    boolean isPassing(int percentage);

                                    default String label(int percentage) {
                                        return isPassing(percentage) ? "Passed" : "Needs Review";
                                    }
                                }
                                """
                        )
                ),
                "What makes an interface a valid @FunctionalInterface?",
                null,
                opts("It has zero methods", "It has exactly one abstract method (default/static methods are allowed)", "It extends Object explicitly", "It cannot be implemented by classes"),
                "B",
                "A functional interface has exactly one abstract method, allowing lambdas and method references to implement it."
        );

        h.upsertQuiz(
                interfaces,
                "quiz-interfaces",
                "Interfaces & Contracts Quiz",
                "Verify interface implementation rules, default methods, and functional interfaces.",
                Difficulty.INTERMEDIATE, 70, 5,
                List.of(
                        mc("How many interfaces can a single Java class implement?", null,
                                opts("Only one", "At most two", "Any number of interfaces", "None if it extends a class"),
                                "C", "A Java class can extend one class and implement multiple interfaces (comma-separated)."),
                        findError("Spot the compilation error in this functional interface:",
                                """
                                1: @FunctionalInterface
                                2: public interface Validator {
                                3:     boolean isValid(String input);
                                4:     String errorMessage();
                                5: }
                                """,
                                opts("Line 1 cannot be placed on public interfaces", "Line 4 violates @FunctionalInterface because there are two abstract methods", "Line 3 cannot return boolean", "Line 2 needs extends Object"),
                                "B", "@FunctionalInterface allows only ONE abstract method; adding errorMessage() as a second abstract method causes a compile error."),
                        mc("In a standard Java interface, what is the implicit visibility of an abstract method without a modifier?", null,
                                opts("private", "package-private", "protected", "public"),
                                "D", "Abstract interface methods are implicitly public abstract."),
                        shortAnswer("Which standard java.lang interface lets objects define their natural ordering via compareTo(T o)?", null,
                                "Comparable", List.of("Comparable<T>", "java.lang.Comparable"), "Interface name.",
                                "Implementing Comparable<T> and overriding compareTo lets Collections.sort and TreeSet order objects naturally.")
                )
        );

        return interfaces;
    }
}
