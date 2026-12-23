-- Wild Card stories written by the AI, private to the player who asked for them.
-- Purely additive: no existing table is touched.
CREATE TABLE generated_stories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    slug        VARCHAR(80)  NOT NULL,
    title       VARCHAR(120) NOT NULL,
    content     TEXT         NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_generated_stories_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_generated_stories_slug UNIQUE (slug),
    INDEX idx_generated_stories_user (user_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
