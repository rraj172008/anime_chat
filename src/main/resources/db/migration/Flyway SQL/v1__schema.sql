CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(30)  NOT NULL,
  email         VARCHAR(254) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role          VARCHAR(10)  NOT NULL DEFAULT 'USER',
  created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_username UNIQUE (username),
  CONSTRAINT uq_users_email    UNIQUE (email),
  CONSTRAINT ck_users_role CHECK (role IN ('USER','ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE characters (
  id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
  name                   VARCHAR(100) NOT NULL,
  anime_title            VARCHAR(150) NOT NULL,
  image_filename         VARCHAR(100) NULL,
  short_description      VARCHAR(300) NOT NULL,
  personality_traits     TEXT NOT NULL,
  background             TEXT NOT NULL,
  speaking_style         TEXT NOT NULL,
  behaviour_instructions TEXT NOT NULL,
  example_dialogue       TEXT NOT NULL,
  system_prompt          TEXT NOT NULL,
  active                 BOOLEAN   NOT NULL DEFAULT TRUE,
  created_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FULLTEXT KEY ft_char (name, anime_title, short_description)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE conversations (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id          BIGINT       NOT NULL,
  character_id     BIGINT       NOT NULL,
  title            VARCHAR(120) NOT NULL,
  summary          TEXT NULL,
  summarized_up_to BIGINT NULL,
  created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_conv_user FOREIGN KEY (user_id)      REFERENCES users(id)      ON DELETE CASCADE,
  CONSTRAINT fk_conv_char FOREIGN KEY (character_id) REFERENCES characters(id) ON DELETE CASCADE,
  INDEX idx_conv_user (user_id, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE messages (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  conversation_id BIGINT      NOT NULL,
  role            VARCHAR(10) NOT NULL,
  content         TEXT        NOT NULL,
  created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_msg_conv FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
  CONSTRAINT ck_msg_role CHECK (role IN ('USER','CHARACTER')),
  INDEX idx_msg_conv (conversation_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE character_memories (
  id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id                BIGINT       NOT NULL,
  character_id           BIGINT       NOT NULL,
  fact_key               VARCHAR(60)  NOT NULL,
  fact_value             VARCHAR(500) NOT NULL,
  importance             TINYINT      NOT NULL DEFAULT 3,
  source_conversation_id BIGINT       NOT NULL,
  created_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_memory UNIQUE (user_id, character_id, fact_key),
  CONSTRAINT fk_mem_user FOREIGN KEY (user_id)                REFERENCES users(id)         ON DELETE CASCADE,
  CONSTRAINT fk_mem_char FOREIGN KEY (character_id)           REFERENCES characters(id)    ON DELETE CASCADE,
  CONSTRAINT fk_mem_conv FOREIGN KEY (source_conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
  FULLTEXT KEY ft_memory (fact_key, fact_value)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;