-- Membership rows belong to their profile. Shared course rows have an independent lifetime.
ALTER TABLE course_profile DROP CONSTRAINT fk_course_profile_profile;
ALTER TABLE course_profile ADD CONSTRAINT fk_course_profile_profile
    FOREIGN KEY (profile_id) REFERENCES profile(id) ON DELETE CASCADE;
CREATE INDEX ix_course_profile_profile ON course_profile(profile_id, course_id);
