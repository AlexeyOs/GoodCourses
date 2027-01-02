package net.os.goodcourses.repository.storage;

import jakarta.persistence.LockModeType;
import net.os.goodcourses.entity.FeedBack;
import net.os.goodcourses.entity.FeedbackRevision;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.repository.projection.CourseRatingProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FeedBackRepository extends JpaRepository<FeedBack, Long> {
    @EntityGraph(attributePaths = {"course", "proposedRevision", "publishedRevision"})
    Page<FeedBack> findAllByProfileIdOrderByStartDateDescIdDesc(long profileId, Pageable pageable);

    @EntityGraph(attributePaths = {"course", "proposedRevision", "publishedRevision"})
    Optional<FeedBack> findByIdAndProfileId(long id, long profileId);

    @EntityGraph(attributePaths = {"course", "proposedRevision", "publishedRevision"})
    Optional<FeedBack> findOneById(long id);

    @EntityGraph(attributePaths = {"course", "proposedRevision"})
    @Query("select f from FeedBack f where f.moderationStatus = :status order by f.submittedAt asc nulls first, f.id asc")
    Page<FeedBack> queue(@Param("status") ModerationStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"course", "proposedRevision"})
    @Query("select f from FeedBack f where f.publishedRevision is not null order by f.submittedAt asc nulls first, f.id asc")
    Page<FeedBack> publishedQueue(Pageable pageable);

    boolean existsByCourseIdAndProfileId(long courseId, long profileId);

    @Query(value = "select id from profile where id = :owner for key share", nativeQuery = true)
    Optional<Long> lockProfile(@Param("owner") long profileId);

    @Query("select f.course.id from FeedBack f where f.id = :id")
    Optional<Long> findCourseId(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FeedBack f where f.id = :id")
    Optional<FeedBack> lockById(@Param("id") long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FeedBack f where f.id = :id and f.profileId = :owner")
    Optional<FeedBack> lockOwned(@Param("id") long id, @Param("owner") long profileId);

    @Query(value = "select nextval('feedback_seq')", nativeQuery = true)
    long nextFeedbackId();

    @Query(value = "select nextval('feedback_revision_seq')", nativeQuery = true)
    long nextRevisionId();

    @Modifying
    @Query(value = """
        insert into feedback(id, course_id, profile_id, proposed_revision_id, start_date, submitted_at)
        values (:id, :courseId, :profileId, :revision, current_timestamp, current_timestamp)
        on conflict on constraint uq_feedback_course_profile do nothing
        """, nativeQuery = true)
    int insertParent(@Param("id") long id, @Param("courseId") long courseId,
                     @Param("profileId") long profileId, @Param("revision") long revision);

    @Modifying
    @Query(value = """
        insert into feedback_revision(id, feedback_id, editor_id, source, description, rating, created_at)
        values (:id, :feedback, :editor, :source, :description, :rating, current_timestamp)
        """, nativeQuery = true)
    void insertRevision(@Param("id") long id, @Param("feedback") long feedbackId,
                        @Param("editor") long editor, @Param("source") String source,
                        @Param("description") String description, @Param("rating") int rating);

    @Query("select r from FeedbackRevision r where r.id = :id")
    FeedbackRevision revision(@Param("id") long id);

    @Modifying
    @Query(value = """
        insert into feedback_decision(feedback_id, reviewed_revision_id, accepted_revision_id,
                                      moderator_id, action, reason)
        values (:id, :reviewed, :accepted, :moderator, :action, :reason)
        """, nativeQuery = true)
    void recordDecision(@Param("id") long id, @Param("reviewed") long reviewed,
                        @Param("accepted") Long accepted, @Param("moderator") long moderator,
                        @Param("action") String action, @Param("reason") String reason);

    @Modifying
    @Query(value = """
        insert into feedback_moderation_audit(moderator_id, feedback_id, action)
        values (:moderator, :id, :action)
        """, nativeQuery = true)
    void recordAudit(@Param("moderator") long moderator, @Param("id") long id, @Param("action") String action);

    @Query("""
        select r from FeedBack f join f.publishedRevision r
        where f.course.id = :courseId and f.course.moderationStatus = PUBLISHED
        order by f.startDate desc, f.id desc
        """)
    Page<FeedbackRevision> publishedForCourse(@Param("courseId") long courseId, Pageable pageable);

    @Query("""
        select avg(r.rating) as average, count(r.rating) as count
        from FeedBack f join f.publishedRevision r
        where f.course.id = :courseId and f.course.moderationStatus = PUBLISHED
        """)
    CourseRatingProjection findRatingSummaryByCourseId(@Param("courseId") long courseId);
}
