-- Daily challenges, points and achievements. Purely additive.
-- Challenge CONTENT lives in classpath:challenges/*.json; the database stores each user's results.

CREATE TABLE challenge_submissions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    challenge_date  DATE         NOT NULL,      -- the user's own local date when they played
    challenge_key   VARCHAR(80)  NOT NULL,
    challenge_type  VARCHAR(16)  NOT NULL,
    attempts        INT          NOT NULL DEFAULT 0,
    completed       BOOLEAN      NOT NULL DEFAULT FALSE,
    answer          VARCHAR(500) NULL,
    outcome         VARCHAR(12)  NULL,          -- CORRECT / WRONG / DONE
    points          INT          NOT NULL DEFAULT 0,
    ai_reply        VARCHAR(1000) NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at    TIMESTAMP    NULL,
    CONSTRAINT fk_challenge_sub_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    -- This constraint is what makes a double reward impossible, even with two simultaneous requests.
    CONSTRAINT uq_challenge_sub UNIQUE (user_id, challenge_date, challenge_key),
    INDEX idx_challenge_sub_user_date (user_id, challenge_date),
    INDEX idx_challenge_sub_key (challenge_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE challenge_bonuses (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    challenge_date  DATE   NOT NULL,
    points          INT    NOT NULL,
    CONSTRAINT fk_challenge_bonus_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_challenge_bonus UNIQUE (user_id, challenge_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_achievements (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT      NOT NULL,
    achievement_key VARCHAR(40) NOT NULL,
    unlocked_at     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_achievements_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_user_achievements UNIQUE (user_id, achievement_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
