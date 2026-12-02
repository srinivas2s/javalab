-- JavaLab Java Playground & DSA Practice tables

CREATE SEQUENCE dsa_problems_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE dsa_submissions_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE dsa_problems (
    id BIGINT PRIMARY KEY,
    slug VARCHAR(100) NOT NULL,
    title VARCHAR(160) NOT NULL,
    category VARCHAR(80) NOT NULL,
    difficulty VARCHAR(24) NOT NULL,
    sort_order INTEGER NOT NULL,
    estimated_minutes INTEGER NOT NULL,
    description TEXT NOT NULL,
    examples_json TEXT NOT NULL,
    hint_text TEXT NOT NULL,
    starter_code TEXT NOT NULL,
    test_harness_code TEXT NOT NULL,
    CONSTRAINT uk_dsa_problems_slug UNIQUE (slug)
);
CREATE INDEX idx_dsa_problems_sort ON dsa_problems (sort_order);

CREATE TABLE dsa_submissions (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    problem_id BIGINT NOT NULL,
    source_code TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    passed_tests INTEGER NOT NULL DEFAULT 0,
    total_tests INTEGER NOT NULL DEFAULT 0,
    execution_ms BIGINT NOT NULL DEFAULT 0,
    compiler_output TEXT NULL,
    submitted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_dsa_submissions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_dsa_submissions_problem FOREIGN KEY (problem_id) REFERENCES dsa_problems (id) ON DELETE CASCADE
);
CREATE INDEX idx_dsa_submissions_user_problem ON dsa_submissions (user_id, problem_id, submitted_at DESC);
CREATE INDEX idx_dsa_submissions_problem_id ON dsa_submissions (problem_id);
