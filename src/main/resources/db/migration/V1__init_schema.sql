-- JavaLab initial schema (PostgreSQL & H2 PostgreSQL-mode compatible)

CREATE SEQUENCE users_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE user_preferences_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE topics_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE lessons_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE quizzes_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE exercises_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE lesson_progress_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE quiz_attempts_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE quiz_attempt_answers_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE bookmarks_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE study_activities_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'ROLE_LEARNER',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE user_preferences (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    learning_goal VARCHAR(240) NOT NULL DEFAULT 'Build strong core Java foundations',
    theme VARCHAR(16) NOT NULL DEFAULT 'LIGHT',
    daily_goal_minutes INTEGER NOT NULL DEFAULT 20,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_user_preferences_user UNIQUE (user_id),
    CONSTRAINT fk_user_preferences_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE INDEX idx_user_preferences_user_id ON user_preferences (user_id);

CREATE TABLE topics (
    id BIGINT PRIMARY KEY,
    slug VARCHAR(100) NOT NULL,
    title VARCHAR(140) NOT NULL,
    module_name VARCHAR(100) NOT NULL,
    module_order INTEGER NOT NULL,
    sort_order INTEGER NOT NULL,
    description VARCHAR(500) NOT NULL,
    difficulty VARCHAR(24) NOT NULL,
    estimated_minutes INTEGER NOT NULL,
    prerequisite_topic_id BIGINT NULL,
    accent_color VARCHAR(32) NOT NULL DEFAULT 'coral',
    CONSTRAINT uk_topics_slug UNIQUE (slug),
    CONSTRAINT fk_topics_prerequisite FOREIGN KEY (prerequisite_topic_id) REFERENCES topics (id) ON DELETE SET NULL
);
CREATE INDEX idx_topics_prerequisite_id ON topics (prerequisite_topic_id);
CREATE INDEX idx_topics_sort_order ON topics (module_order, sort_order);

CREATE TABLE lessons (
    id BIGINT PRIMARY KEY,
    topic_id BIGINT NOT NULL,
    slug VARCHAR(120) NOT NULL,
    title VARCHAR(160) NOT NULL,
    sort_order INTEGER NOT NULL,
    estimated_minutes INTEGER NOT NULL,
    summary VARCHAR(500) NOT NULL,
    learning_objectives TEXT NOT NULL,
    content_sections_json TEXT NOT NULL,
    knowledge_check_prompt TEXT NOT NULL,
    knowledge_check_code TEXT NULL,
    knowledge_check_options_json TEXT NOT NULL,
    knowledge_check_answer VARCHAR(255) NOT NULL,
    knowledge_check_explanation TEXT NOT NULL,
    CONSTRAINT uk_lessons_slug UNIQUE (slug),
    CONSTRAINT fk_lessons_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE
);
CREATE INDEX idx_lessons_topic_id ON lessons (topic_id, sort_order);

CREATE TABLE quizzes (
    id BIGINT PRIMARY KEY,
    topic_id BIGINT NOT NULL,
    slug VARCHAR(120) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500) NOT NULL,
    difficulty VARCHAR(24) NOT NULL,
    pass_percentage INTEGER NOT NULL DEFAULT 70,
    estimated_minutes INTEGER NOT NULL,
    CONSTRAINT uk_quizzes_slug UNIQUE (slug),
    CONSTRAINT fk_quizzes_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE
);
CREATE INDEX idx_quizzes_topic_id ON quizzes (topic_id);

CREATE TABLE exercises (
    id BIGINT PRIMARY KEY,
    quiz_id BIGINT NOT NULL,
    sort_order INTEGER NOT NULL,
    exercise_type VARCHAR(32) NOT NULL,
    prompt TEXT NOT NULL,
    code_snippet TEXT NULL,
    options_json TEXT NULL,
    correct_answer VARCHAR(500) NOT NULL,
    accepted_answers_json TEXT NULL,
    answer_hint VARCHAR(255) NULL,
    explanation TEXT NOT NULL,
    CONSTRAINT fk_exercises_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE
);
CREATE INDEX idx_exercises_quiz_id ON exercises (quiz_id, sort_order);

CREATE TABLE lesson_progress (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    lesson_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL,
    knowledge_check_passed BOOLEAN NOT NULL DEFAULT FALSE,
    last_viewed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE NULL,
    CONSTRAINT uk_lesson_progress_user_lesson UNIQUE (user_id, lesson_id),
    CONSTRAINT fk_lesson_progress_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_lesson_progress_lesson FOREIGN KEY (lesson_id) REFERENCES lessons (id) ON DELETE CASCADE
);
CREATE INDEX idx_lesson_progress_user_id ON lesson_progress (user_id);
CREATE INDEX idx_lesson_progress_lesson_id ON lesson_progress (lesson_id);

CREATE TABLE quiz_attempts (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    quiz_id BIGINT NOT NULL,
    score INTEGER NOT NULL,
    total_questions INTEGER NOT NULL,
    percentage INTEGER NOT NULL,
    passed BOOLEAN NOT NULL,
    duration_seconds INTEGER NOT NULL DEFAULT 0,
    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_quiz_attempts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_quiz_attempts_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE
);
CREATE INDEX idx_quiz_attempts_user_submitted ON quiz_attempts (user_id, submitted_at DESC);
CREATE INDEX idx_quiz_attempts_quiz_id ON quiz_attempts (quiz_id);

CREATE TABLE quiz_attempt_answers (
    id BIGINT PRIMARY KEY,
    attempt_id BIGINT NOT NULL,
    exercise_id BIGINT NOT NULL,
    submitted_answer VARCHAR(500) NOT NULL,
    correct BOOLEAN NOT NULL,
    CONSTRAINT fk_quiz_attempt_answers_attempt FOREIGN KEY (attempt_id) REFERENCES quiz_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_quiz_attempt_answers_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE CASCADE
);
CREATE INDEX idx_quiz_attempt_answers_attempt_id ON quiz_attempt_answers (attempt_id);
CREATE INDEX idx_quiz_attempt_answers_exercise_id ON quiz_attempt_answers (exercise_id);

CREATE TABLE bookmarks (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    target_type VARCHAR(24) NOT NULL,
    target_key VARCHAR(64) NOT NULL,
    topic_id BIGINT NULL,
    lesson_id BIGINT NULL,
    exercise_id BIGINT NULL,
    note VARCHAR(280) NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_bookmarks_user_target UNIQUE (user_id, target_key),
    CONSTRAINT fk_bookmarks_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_bookmarks_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE,
    CONSTRAINT fk_bookmarks_lesson FOREIGN KEY (lesson_id) REFERENCES lessons (id) ON DELETE CASCADE,
    CONSTRAINT fk_bookmarks_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE CASCADE
);
CREATE INDEX idx_bookmarks_user_created ON bookmarks (user_id, created_at DESC);
CREATE INDEX idx_bookmarks_topic_id ON bookmarks (topic_id);
CREATE INDEX idx_bookmarks_lesson_id ON bookmarks (lesson_id);
CREATE INDEX idx_bookmarks_exercise_id ON bookmarks (exercise_id);

CREATE TABLE study_activities (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    activity_date DATE NOT NULL,
    activity_type VARCHAR(32) NOT NULL,
    reference_key VARCHAR(64) NOT NULL,
    minutes_spent INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_study_activities_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE INDEX idx_study_activities_user_date ON study_activities (user_id, activity_date);
