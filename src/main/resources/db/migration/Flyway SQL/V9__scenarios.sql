-- What If? scenarios. Purely additive.

CREATE TABLE scenarios (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    title       VARCHAR(120) NOT NULL,
    genre       VARCHAR(40)  NOT NULL,
    premise     VARCHAR(600) NOT NULL,
    status      VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    user_turns  INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_scenarios_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_scenarios_user_updated (user_id, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- The cast keeps a short snapshot so the scenario stays stable if a character is edited or removed later.
CREATE TABLE scenario_characters (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    scenario_id   BIGINT       NOT NULL,
    character_id  BIGINT       NULL,
    name          VARCHAR(100) NOT NULL,
    brief         VARCHAR(900) NOT NULL,
    CONSTRAINT fk_scenario_chars_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_scenario_chars_character FOREIGN KEY (character_id) REFERENCES characters(id) ON DELETE SET NULL,
    INDEX idx_scenario_chars_scenario (scenario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE scenario_turns (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    scenario_id   BIGINT       NOT NULL,
    role          VARCHAR(10)  NOT NULL,
    content       TEXT         NOT NULL,
    choices_json  VARCHAR(1200) NULL,
    created_at    TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_scenario_turns_scenario FOREIGN KEY (scenario_id) REFERENCES scenarios(id) ON DELETE CASCADE,
    INDEX idx_scenario_turns_scenario (scenario_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
