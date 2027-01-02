ALTER TABLE course
    ADD COLUMN moderation_status varchar(24),
    ADD COLUMN version bigint NOT NULL DEFAULT 0,
    ADD COLUMN submitter_id bigint REFERENCES profile(id) ON DELETE SET NULL,
    ADD COLUMN submission_key uuid,
    ADD COLUMN submitted_at timestamptz,
    ADD COLUMN decided_by bigint,
    ADD COLUMN decided_at timestamptz,
    ADD COLUMN decision_reason varchar(1000),
    ADD CONSTRAINT uq_course_submission UNIQUE (submitter_id, submission_key);

UPDATE course
SET moderation_status = CASE
    WHEN visible THEN 'PUBLISHED'
    WHEN status = 0 THEN 'PENDING'
    ELSE 'LEGACY_HIDDEN'
END;

ALTER TABLE course
    ALTER COLUMN moderation_status SET NOT NULL,
    ADD CONSTRAINT chk_course_moderation_status CHECK
        (moderation_status IN ('PENDING', 'PUBLISHED', 'CHANGES_REQUESTED', 'UNPUBLISHED', 'LEGACY_HIDDEN')),
    ADD CONSTRAINT chk_course_decision_reason CHECK
        (moderation_status NOT IN ('CHANGES_REQUESTED', 'UNPUBLISHED')
         OR (decision_reason IS NOT NULL AND length(trim(decision_reason)) > 0)),
    DROP COLUMN visible,
    DROP COLUMN status;

CREATE INDEX idx_course_moderation_queue ON course (moderation_status, submitted_at ASC NULLS FIRST, id);
CREATE INDEX idx_course_submitter ON course (submitter_id, submitted_at DESC, id DESC);
