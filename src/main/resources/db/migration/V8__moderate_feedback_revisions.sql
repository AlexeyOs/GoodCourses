CREATE SEQUENCE feedback_revision_seq;
CREATE TABLE feedback_revision (
    id bigint PRIMARY KEY DEFAULT nextval('feedback_revision_seq'),
    feedback_id bigint NOT NULL REFERENCES feedback ON DELETE CASCADE,
    source varchar(12) NOT NULL CHECK (source IN ('AUTHOR','MODERATOR','MIGRATION')),
    editor_id bigint,
    created_at timestamptz NOT NULL,
    description text NOT NULL,
    rating integer CHECK (rating BETWEEN 1 AND 5),
    UNIQUE (feedback_id, id),
    CHECK (source = 'MIGRATION' OR
        (editor_id IS NOT NULL AND rating IS NOT NULL AND
         char_length(description) BETWEEN 1 AND 2000 AND btrim(description) <> ''))
);
ALTER TABLE feedback
    ADD COLUMN moderation_status varchar(20) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN proposed_revision_id bigint,
    ADD COLUMN published_revision_id bigint,
    ADD COLUMN submitted_at timestamptz,
    ADD COLUMN decision_reason varchar(1000),
    ADD COLUMN version bigint NOT NULL DEFAULT 0,
    DROP CONSTRAINT fk_feedback_profile,
    ADD CONSTRAINT fk_feedback_profile FOREIGN KEY (profile_id) REFERENCES profile ON DELETE CASCADE;

INSERT INTO feedback_revision(feedback_id, source, description, rating, created_at)
SELECT id, 'MIGRATION', description, rating, coalesce(last_update, start_date) FROM feedback;
UPDATE feedback f
SET moderation_status = 'PUBLISHED', proposed_revision_id = r.id, published_revision_id = r.id,
    submitted_at = coalesce(f.last_update, f.start_date)
FROM feedback_revision r WHERE r.feedback_id = f.id;

ALTER TABLE feedback
    ALTER COLUMN proposed_revision_id SET NOT NULL,
    ADD CONSTRAINT fk_feedback_proposed_revision FOREIGN KEY (id, proposed_revision_id)
        REFERENCES feedback_revision(feedback_id, id) DEFERRABLE INITIALLY DEFERRED,
    ADD CONSTRAINT fk_feedback_published_revision FOREIGN KEY (id, published_revision_id)
        REFERENCES feedback_revision(feedback_id, id) DEFERRABLE INITIALLY DEFERRED,
    ADD CHECK (moderation_status IN ('PENDING','PUBLISHED','CHANGES_REQUESTED','UNPUBLISHED')),
    ADD CHECK (moderation_status <> 'PUBLISHED' OR published_revision_id = proposed_revision_id AND published_revision_id IS NOT NULL),
    ADD CHECK (moderation_status <> 'UNPUBLISHED' OR published_revision_id IS NULL),
    ADD CHECK (moderation_status NOT IN ('CHANGES_REQUESTED','UNPUBLISHED') OR
        decision_reason IS NOT NULL AND btrim(decision_reason) <> ''),
    DROP COLUMN description,
    DROP COLUMN rating;
CREATE INDEX feedback_queue ON feedback(moderation_status, submitted_at NULLS FIRST, id);
CREATE INDEX feedback_owner ON feedback(profile_id, start_date DESC, id DESC);
CREATE INDEX feedback_public ON feedback(course_id, id) WHERE published_revision_id IS NOT NULL;

CREATE TABLE feedback_decision (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    feedback_id bigint NOT NULL REFERENCES feedback ON DELETE CASCADE,
    reviewed_revision_id bigint NOT NULL,
    accepted_revision_id bigint,
    moderator_id bigint NOT NULL,
    action varchar(20) NOT NULL CHECK (action IN ('publish','edit-and-publish','return','unpublish')),
    decided_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reason varchar(1000),
    FOREIGN KEY (feedback_id, reviewed_revision_id) REFERENCES feedback_revision(feedback_id, id)
        DEFERRABLE INITIALLY DEFERRED,
    FOREIGN KEY (feedback_id, accepted_revision_id) REFERENCES feedback_revision(feedback_id, id)
        DEFERRABLE INITIALLY DEFERRED,
    CHECK ((action IN ('publish','edit-and-publish')) = (accepted_revision_id IS NOT NULL)),
    CHECK ((action IN ('return','unpublish')) = (reason IS NOT NULL AND btrim(reason) <> ''))
);
CREATE INDEX feedback_decision_parent ON feedback_decision(feedback_id);

CREATE TABLE feedback_moderation_audit (
    moderator_id bigint NOT NULL,
    feedback_id bigint NOT NULL,
    action varchar(20) NOT NULL CHECK (action IN ('publish','edit-and-publish','return','unpublish')),
    decided_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX feedback_audit_retention ON feedback_moderation_audit(decided_at);

-- Deployment grants CRUD on future tables to the runtime role. Narrow those
-- grants for every recipient without assuming an environment-specific role name.
DO $permissions$
DECLARE
    grant_row record;
    recipient text;
BEGIN
    FOR grant_row IN
        SELECT c.relname, a.grantee, pg_get_userbyid(a.grantee) AS name,
               bool_or(a.privilege_type = 'SELECT') AS could_read,
               bool_or(a.privilege_type = 'INSERT') AS could_insert
        FROM pg_class c
        CROSS JOIN LATERAL aclexplode(c.relacl) a
        WHERE c.oid IN ('feedback_revision'::regclass, 'feedback_decision'::regclass,
                        'feedback_moderation_audit'::regclass) AND a.grantee <> c.relowner
        GROUP BY c.relname, a.grantee
    LOOP
        recipient := CASE WHEN grant_row.grantee = 0 THEN 'PUBLIC' ELSE quote_ident(grant_row.name) END;
        EXECUTE format('REVOKE ALL ON TABLE %I FROM %s', grant_row.relname, recipient);
        IF grant_row.grantee <> 0 THEN
            IF grant_row.could_insert THEN
                EXECUTE format('GRANT INSERT ON TABLE %I TO %s', grant_row.relname, recipient);
            END IF;
            IF grant_row.could_read AND grant_row.relname <> 'feedback_moderation_audit' THEN
                EXECUTE format('GRANT SELECT ON TABLE %I TO %s', grant_row.relname, recipient);
            END IF;
        END IF;
    END LOOP;
END;
$permissions$;

-- An operator grants EXECUTE to the maintenance role, and schedules this function.
-- Its caller cannot select audit records or choose a retention interval.
CREATE FUNCTION purge_expired_feedback_audit() RETURNS void
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog
AS $purge$
    DELETE FROM public.feedback_moderation_audit WHERE decided_at <= CURRENT_TIMESTAMP - interval '720 hours';
$purge$;
REVOKE ALL ON FUNCTION purge_expired_feedback_audit() FROM PUBLIC;
DO $maintenance$
DECLARE
    recipient name;
BEGIN
    FOR recipient IN
        SELECT DISTINCT pg_get_userbyid(a.grantee)
        FROM pg_proc p CROSS JOIN LATERAL aclexplode(p.proacl) a
        WHERE p.oid = 'purge_expired_feedback_audit()'::regprocedure
          AND a.grantee <> 0 AND a.grantee <> p.proowner
    LOOP
        EXECUTE format('REVOKE ALL ON FUNCTION purge_expired_feedback_audit() FROM %I', recipient);
    END LOOP;
END;
$maintenance$;
