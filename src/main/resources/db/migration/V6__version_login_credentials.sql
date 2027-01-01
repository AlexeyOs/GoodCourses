ALTER TABLE profile
    ADD COLUMN session_version BIGINT NOT NULL DEFAULT 0 CHECK (session_version >= 0);

-- Tokens issued before versioning cannot prove which password authenticated them.
DELETE FROM persistent_logins;
ALTER TABLE persistent_logins
    ALTER COLUMN username TYPE VARCHAR(100),
    ADD COLUMN session_version BIGINT NOT NULL,
    ADD CONSTRAINT fk_persistent_login_profile FOREIGN KEY (username)
        REFERENCES profile(uid) ON DELETE CASCADE ON UPDATE CASCADE;
CREATE INDEX idx_persistent_logins_username ON persistent_logins (username);
