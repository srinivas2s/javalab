# JavaLab — Java Learning & Practice Platform

JavaLab is a full-stack, server-rendered SaaS learning platform built with **Java 21**, **Spring Boot 3.5**, **Spring Security**, **Spring Data JPA / Hibernate**, **Flyway**, **PostgreSQL** (with an H2 local development profile), and **Thymeleaf**. Learners progress from Java syntax fundamentals to OOP, collections, generics, NIO.2 file handling, streams, and JUnit 5 testing with real persisted activity tracking.

## Features

- **Public Landing & Auth**: Curriculum overview, dashboard preview, account registration with BCrypt password hashing, Spring Security form login, CSRF protection, and optional environment-configured demo mode.
- **Learner Dashboard**: Real course completion ring, Continue Learning resume card, daily goal & streak tracker derived strictly from persisted study activity, interactive 7-day SVG activity chart, and weak-topic review picks.
- **18-Topic Java Roadmap (4 Modules)**: Searchable and filterable by difficulty (`Beginner`, `Intermediate`, `Advanced`), progress status, and bookmarks, with prerequisite guidance.
- **Interactive Lessons**: Clear learning objectives, copyable syntax-highlighted Java 21 code examples, inline Quick Knowledge Checks, lesson completion persistence, and prev/next navigation.
- **Practice Quizzes (4 Exercise Types)**: One-question-at-a-time runner supporting `Multiple Choice`, `Predict the Output`, `Find the Error`, and `Short Answer`, with keyboard shortcuts, full answer explanations, retry support, and historical attempt review.
- **Java 21 & DSA Playground**: Write, compile, and run live Java 21 code with custom `stdin` in an isolated bounded JVM subprocess, or solve 8 curated DSA challenges (`Two Sum`, `Valid Parentheses`, `Valid Palindrome`, `Binary Search`, `Merge Two Sorted Arrays`, `Maximum Subarray`, `Longest Unique Substring`, `Group Anagrams`) with automated test-case verification and saved submissions.
- **Progress, Bookmarks & Preferences**: Real missed-question review, topic/lesson/exercise bookmarks, and persistent profile preferences (display name, learning goal, daily study target, Light/Dark theme).

## Prerequisites

- **Java 21** (JDK 21+)
- **Maven 3.9+** (or use the included Maven Wrapper `./mvnw` / `mvnw.cmd`)
- **PostgreSQL 15+** (or Docker Desktop with `docker-compose.yml`) for production/default profile, **or** use the `local` profile with embedded H2

## Configuration & Database Setup

### Option A: PostgreSQL (Default Profile)

1. Copy `.env.example` to `.env` (`.env` is gitignored) or set environment variables:
   - `DB_URL` (default `jdbc:postgresql://localhost:5432/javalab`)
   - `DB_USERNAME` (default `javalab`)
   - `DB_PASSWORD` (required for your PostgreSQL instance)
2. Start PostgreSQL via Docker Compose (optional):
   ```bash
   docker compose up -d
   ```
3. Run the application (Flyway automatically creates the schema via `V1__init_schema.sql` and `CurriculumSeedService` seeds the starter curriculum idempotently):
   ```bash
   ./mvnw spring-boot:run
   ```

### Option B: Local Development Profile (H2 in PostgreSQL Mode)

If PostgreSQL is not available locally, run with the documented `local` profile (`application-local.yml`), which stores data in `./.local-data/javalab` using H2 `MODE=PostgreSQL` and enables Swagger UI at `/swagger-ui.html`:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

### Optional Demo Account Setup

JavaLab never hardcodes credentials in version control and never seeds fake learner activity. To enable a quick Demo Learner sign-in button on `/login` for local evaluation, set:

```bash
JAVALAB_DEMO_ENABLED=true
JAVALAB_DEMO_EMAIL=demo@javalab.local
JAVALAB_DEMO_PASSWORD=YourLocalDemoPassword123
JAVALAB_DEMO_NAME="Alex Rivera"
```

Then visit `http://localhost:8080`.

## Deploying to Vercel (Container Runtime)

JavaLab includes a multi-stage [Dockerfile](Dockerfile) and [vercel.json](vercel.json) (`"framework": "container"`) so Vercel can build and run the Spring Boot application on Fluid Compute, along with `spring-session-jdbc` (`V2__spring_session.sql`) so learner sessions persist across scale-to-zero container restarts.

1. Provision a managed PostgreSQL database (for example **Neon**, **Supabase**, or **Vercel Marketplace Postgres**).
2. Import the Git repository in Vercel (or run `vercel --prod` after installing Vercel CLI).
3. Set these **Environment Variables** in your Vercel Project Settings:
   - `DB_URL` — `jdbc:postgresql://<host>:5432/<dbname>?sslmode=require`
   - `DB_USERNAME` — database user
   - `DB_PASSWORD` — database password
4. Deploy. Flyway automatically applies `V1__init_schema.sql` and `V2__spring_session.sql`, and seeds the starter curriculum on startup.

*(The same `Dockerfile` also deploys cleanly on always-on JVM container platforms such as Render, Railway, or Fly.io if you prefer zero serverless cold starts.)*

## Running Automated Tests & Build

```bash
# Run unit and integration test suite (uses isolated H2 PostgreSQL-mode test profile)
./mvnw test

# Package executable JAR
./mvnw clean package
```

## API Overview

Interactive OpenAPI documentation is available in the `local` profile at `/swagger-ui.html` (`/v3/api-docs`). Core authenticated REST endpoints:

- `GET /api/topics`, `GET /api/topics/{id}` — List/filter roadmap topics and topic details
- `GET /api/lessons/{id}`, `POST /api/lessons/{id}/complete`, `POST /api/lessons/{id}/knowledge-check` — Study and complete lessons
- `GET /api/quizzes/{id}`, `POST /api/quizzes/{id}/attempts`, `GET /api/quizzes/attempts/{attemptId}` — Quiz questions, graded submission, and attempt review
- `GET /api/playground/problems`, `GET /api/playground/problems/{slug}`, `POST /api/playground/run`, `POST /api/playground/problems/{slug}/submit` — Live Java 21 sandbox and DSA test-case verification
- `GET /api/progress` — Real persisted learner metrics, 7-day activity, and review picks
- `GET /api/bookmarks`, `POST /api/bookmarks`, `DELETE /api/bookmarks/{id}` — Manage topic/lesson/exercise bookmarks
- `GET /api/profile`, `PUT /api/profile`, `PATCH /api/profile/theme` — Manage profile preferences and theme

## Architecture Overview

- `controller.web` / `controller.api`: Thin MVC page controllers (Thymeleaf) and JSON REST controllers (`ApiResponse<T>`).
- `service` / `service.seed`: Business logic, quiz grading, real streak/weekly calculations, and repeatable curriculum seeding (`CurriculumSeedService`).
- `repository`: Spring Data JPA repositories with targeted `JOIN FETCH` queries (no `MultipleBagFetchException`) and user-scoped lookups.
- `domain.entity` / `domain.enums`: JPA entities mapped cleanly to Flyway-managed tables (`users`, `user_preferences`, `topics`, `lessons`, `quizzes`, `exercises`, `lesson_progress`, `quiz_attempts`, `quiz_attempt_answers`, `bookmarks`, `study_activities`).
- `security` / `config` / `exception`: BCrypt password hashing, session-based authentication, JSON `401` entry point for `/api/**`, CSRF protection, and centralized `@ControllerAdvice` exception handling.
