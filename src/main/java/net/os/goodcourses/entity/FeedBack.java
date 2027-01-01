package net.os.goodcourses.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;
import java.time.Instant;

@Entity
@Table(name = "feedback")
public class FeedBack extends AbstractEntity<Long> {
    @Id
    private Long id;

    @Column(name = "profile_id", nullable = false)
    private long profileId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposed_revision_id")
    private FeedbackRevision proposedRevision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "published_revision_id")
    private FeedbackRevision publishedRevision;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", nullable = false)
    private ModerationStatus moderationStatus;

    @Version
    private long version;
    @Column(name = "decision_reason")
    private String decisionReason;
    @Column(name = "start_date", nullable = false)
    private Timestamp startDate;
    @Column(name = "last_update")
    private Timestamp lastUpdate;
    @Column(name = "submitted_at")
    private Instant submittedAt;

    public void submit(FeedbackRevision revision, Instant now) {
        proposedRevision = revision;
        submittedAt = now;
        lastUpdate = Timestamp.from(now);
        moderationStatus = ModerationStatus.PENDING;
        decisionReason = null;
    }

    public void publish(FeedbackRevision revision, boolean edited, Instant now) {
        proposedRevision = revision;
        publishedRevision = revision;
        if (edited) {
            lastUpdate = Timestamp.from(now);
        }
        moderationStatus = ModerationStatus.PUBLISHED;
        decisionReason = null;
    }

    public void returnForChanges(String reason) {
        moderationStatus = ModerationStatus.CHANGES_REQUESTED;
        decisionReason = reason;
    }

    public void unpublish(String reason) {
        moderationStatus = ModerationStatus.UNPUBLISHED;
        publishedRevision = null;
        decisionReason = reason;
    }

    @Override
    public Long getId() { return id; }
    public long getProfileId() { return profileId; }
    public Course getCourse() { return course; }
    public FeedbackRevision getProposedRevision() { return proposedRevision; }
    public FeedbackRevision getPublishedRevision() { return publishedRevision; }
    public ModerationStatus getModerationStatus() { return moderationStatus; }
    public long getVersion() { return version; }
    public String getDecisionReason() { return decisionReason; }
    public Timestamp getStartDate() { return startDate; }
    public Timestamp getSubmissionDate() { return submittedAt == null ? null : Timestamp.from(submittedAt); }
    public Timestamp getLastUpdate() { return lastUpdate; }
}
