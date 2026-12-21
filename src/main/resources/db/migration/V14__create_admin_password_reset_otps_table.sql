CREATE TABLE IF NOT EXISTS admin_password_reset_otps (
    id            BIGSERIAL PRIMARY KEY,
    admin_id      BIGINT       NOT NULL REFERENCES admins(id) ON DELETE CASCADE,
    otp_hash      VARCHAR(255) NOT NULL,
    expires_at    TIMESTAMP    NOT NULL,
    attempt_count INTEGER      NOT NULL DEFAULT 0,
    resend_count  INTEGER      NOT NULL DEFAULT 0,
    verified      BOOLEAN      NOT NULL DEFAULT FALSE,
    last_sent_at  TIMESTAMP    NOT NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_admin_password_reset_otps_admin_id ON admin_password_reset_otps(admin_id);
