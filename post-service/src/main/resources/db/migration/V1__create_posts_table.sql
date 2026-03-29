-- V1__create_posts_table.sql
CREATE TABLE posts (
    id           BIGSERIAL    PRIMARY KEY,
    title        VARCHAR(255) NOT NULL,
    slug         VARCHAR(300) NOT NULL UNIQUE,
    content      TEXT         NOT NULL,
    excerpt      TEXT,
    author_id    BIGINT       NOT NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    view_count   INTEGER      NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    published_at TIMESTAMPTZ
);

CREATE TABLE post_tags (
    post_id BIGINT      NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
    tag     VARCHAR(50) NOT NULL,
    PRIMARY KEY (post_id, tag)
);

CREATE INDEX idx_posts_slug       ON posts(slug);
CREATE INDEX idx_posts_author     ON posts(author_id);
CREATE INDEX idx_posts_status     ON posts(status);
CREATE INDEX idx_posts_published  ON posts(published_at DESC) WHERE status = 'PUBLISHED';

-- Seed posts
INSERT INTO posts (title, slug, content, excerpt, author_id, status, published_at)
VALUES
(
    'Getting Started with Spring Boot 3',
    'getting-started-spring-boot-3',
    '# Getting Started with Spring Boot 3\n\nSpring Boot 3 brings native compilation, improved observability, and Jakarta EE 10 support...',
    'A practical intro to Spring Boot 3 features for Java developers.',
    1, 'PUBLISHED', NOW()
),
(
    'Docker Multi-Stage Builds for Java',
    'docker-multi-stage-builds-java',
    '# Docker Multi-Stage Builds\n\nMulti-stage builds let you separate the build environment from the runtime environment...',
    'Cut your Java Docker image size from 700MB to under 200MB.',
    1, 'PUBLISHED', NOW()
),
(
    'Kubernetes Probes Explained',
    'kubernetes-probes-explained',
    '# Kubernetes Probes\n\nLiveness, readiness, and startup probes are the three pillars of zero-downtime deployments...',
    'Master liveness, readiness, and startup probes for Spring Boot on K8s.',
    1, 'DRAFT', NULL
);

INSERT INTO post_tags (post_id, tag) VALUES
(1, 'java'), (1, 'spring-boot'),
(2, 'docker'), (2, 'java'), (2, 'devops'),
(3, 'kubernetes'), (3, 'devops');
