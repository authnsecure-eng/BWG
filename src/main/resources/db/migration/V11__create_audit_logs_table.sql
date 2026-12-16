-- Audit trail for admin actions (survey status changes, officer
-- activation/deactivation, etc.) - previously there was no record of who
-- changed what, only basic per-request trace logging.

CREATE TABLE IF NOT EXISTS audit_logs (
    id            BIGSERIAL PRIMARY KEY,
    actor_type    VARCHAR(20)   NOT NULL,
    actor_id      BIGINT,
    actor_name    VARCHAR(150),
    action        VARCHAR(50)   NOT NULL,
    entity_type   VARCHAR(50)   NOT NULL,
    entity_id     BIGINT,
    details       VARCHAR(500),
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_audit_logs_created_at ON audit_logs(created_at);
