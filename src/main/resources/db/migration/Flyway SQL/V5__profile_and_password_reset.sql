-- Profile details on the users table.
ALTER TABLE users
  ADD COLUMN date_of_birth DATE         NULL,
  ADD COLUMN phone         VARCHAR(20)  NULL,
  ADD COLUMN avatar_url    VARCHAR(500) NULL;

-- One-time password reset links. Only a SHA-256 hash of the token is stored.
CREATE TABLE password_reset_tokens (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT       NOT NULL,
  token_hash VARCHAR(64)  NOT NULL,
  expires_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_prt_hash UNIQUE (token_hash),
  CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_prt_user (user_id),
  INDEX idx_prt_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
