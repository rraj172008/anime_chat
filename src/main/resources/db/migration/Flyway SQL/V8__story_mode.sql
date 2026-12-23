-- Story Mode. Story CONTENT lives in classpath:stories/*.json (versioned with the code);
-- the database only stores each user's progress, decisions and image references.
-- Purely additive: no existing table is touched.

CREATE TABLE story_progress (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT       NOT NULL,
    story_slug          VARCHAR(80)  NOT NULL,
    episode_number      INT          NOT NULL,
    scene_key           VARCHAR(80)  NOT NULL,
    flags               VARCHAR(1000) NOT NULL DEFAULT '',
    ai_turns            INT          NOT NULL DEFAULT 0,
    steps               INT          NOT NULL DEFAULT 0,
    status              VARCHAR(16)  NOT NULL DEFAULT 'IN_PROGRESS',
    completions         INT          NOT NULL DEFAULT 0,
    last_ending_key     VARCHAR(80)  NULL,
    checkpoint_episode  INT          NOT NULL,
    checkpoint_flags    VARCHAR(1000) NOT NULL DEFAULT '',
    started_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at        TIMESTAMP    NULL,
    CONSTRAINT fk_story_progress_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_story_progress UNIQUE (user_id, story_slug),
    INDEX idx_story_progress_user_updated (user_id, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE story_decisions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    progress_id     BIGINT       NOT NULL,
    episode_number  INT          NOT NULL,
    scene_key       VARCHAR(80)  NOT NULL,
    choice_index    INT          NOT NULL,
    choice_label    VARCHAR(300) NOT NULL,
    flag            VARCHAR(80)  NULL,
    bond_with       VARCHAR(80)  NULL,
    bond_delta      INT          NOT NULL DEFAULT 0,
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_story_decisions_progress FOREIGN KEY (progress_id) REFERENCES story_progress(id) ON DELETE CASCADE,
    INDEX idx_story_decisions_progress (progress_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE story_ai_lines (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    progress_id     BIGINT       NOT NULL,
    episode_number  INT          NOT NULL,
    scene_key       VARCHAR(80)  NOT NULL,
    role            VARCHAR(10)  NOT NULL,
    content         TEXT         NOT NULL,
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_story_ai_lines_progress FOREIGN KEY (progress_id) REFERENCES story_progress(id) ON DELETE CASCADE,
    INDEX idx_story_ai_lines_scene (progress_id, episode_number, scene_key, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE story_endings (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    story_slug      VARCHAR(80)  NOT NULL,
    ending_key      VARCHAR(80)  NOT NULL,
    first_seen_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_story_endings_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_story_endings UNIQUE (user_id, story_slug, ending_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Image references live apart from story text. A story works with none of these rows.
CREATE TABLE story_assets (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    asset_key   VARCHAR(80)  NOT NULL,
    url         VARCHAR(500) NOT NULL,
    credit      VARCHAR(200) NULL,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_story_assets_key UNIQUE (asset_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
