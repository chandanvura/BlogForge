-- V1__create_users_table.sql
CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100),
    bio           TEXT,
    role          VARCHAR(20)  NOT NULL DEFAULT 'AUTHOR',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email    ON users(email);

-- Seed an admin user (password: admin1234)
INSERT INTO users (username, email, password_hash, full_name, role)
VALUES (
    'admin',
    'admin@blogforge.dev',
    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBpwTTyMGORqWm',
    'Platform Admin',
    'ADMIN'
);
