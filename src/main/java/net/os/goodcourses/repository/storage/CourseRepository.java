package net.os.goodcourses.repository.storage;

import jakarta.persistence.LockModeType;
import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.repository.projection.PublicCourseHeader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

import java.util.Optional;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @Query("""
            select c.id as id, c.platform as platform, c.author as author, c.subjectOfStudy as subjectOfStudy,
                   c.link as link, c.finishDate as finishDate
            from Course c where c.moderationStatus = net.os.goodcourses.entity.ModerationStatus.PUBLISHED
            """)
    Page<PublicCourseHeader> published(Pageable pageable);

    @Query("""
            select c.id as id, c.platform as platform, c.author as author,
                   c.subjectOfStudy as subjectOfStudy, c.link as link, c.finishDate as finishDate
            from Course c where c.id = :id and c.moderationStatus = net.os.goodcourses.entity.ModerationStatus.PUBLISHED
            """)
    Optional<PublicCourseHeader> findPublishedById(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Course c where c.id = :id")
    Optional<Course> lockById(long id);

    Optional<Course> findByIdAndSubmitterId(long id, long submitterId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Course c where c.id = :id and c.submitterId = :submitterId")
    Optional<Course> lockByIdAndSubmitterId(long id, long submitterId);

    Page<Course> findBySubmitterIdOrderBySubmittedAtDescIdDesc(long submitterId, Pageable pageable);

    @Query("""
            select c from Course c where c.moderationStatus = :status
            order by c.submittedAt asc nulls first, c.id asc
            """)
    Page<Course> findQueue(ModerationStatus status, Pageable pageable);

    Optional<Course> findBySubmitterIdAndSubmissionKey(long submitterId, UUID submissionKey);

    @Modifying
    @Query(value = """
            insert into course (submitter_id, submission_key, submitted_at, moderation_status,
                                platform, author, subject_of_study, link)
            values (:submitterId, :key, current_timestamp, 'PENDING', :platform, :author, :subject, :link)
            on conflict on constraint uq_course_submission do nothing
            """, nativeQuery = true)
    void insertSubmission(long submitterId, UUID key, String platform, String author, String subject, String link);
}
