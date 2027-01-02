package net.os.goodcourses.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "course")
public class Course extends AbstractFinishDateEntity<Long> {
    private static final long serialVersionUID = 4206575925684228495L;

    @Id
    @SequenceGenerator(name = "COURSE_ID_GENERATOR", sequenceName = "course_seq", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "COURSE_ID_GENERATOR")
    private Long id;

    @Column(length = 60)
    private String platform;
    @Column(length = 60)
    private String author;
    private String description;
    @Column(name = "subject_of_study", length = 120)
    private String subjectOfStudy;
    private String link;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", nullable = false)
    private ModerationStatus moderationStatus = ModerationStatus.PENDING;
    @Version
    private long version;
    @Column(name = "submitter_id", updatable = false)
    private Long submitterId;
    @Column(name = "submission_key", updatable = false)
    private UUID submissionKey;
    @Column(name = "submitted_at")
    private Instant submittedAt;
    @Column(name = "decided_by")
    private Long decidedBy;
    @Column(name = "decided_at")
    private Instant decidedAt;
    @Column(name = "decision_reason")
    private String decisionReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSubjectOfStudy() { return subjectOfStudy; }
    public void setSubjectOfStudy(String subjectOfStudy) { this.subjectOfStudy = subjectOfStudy; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public ModerationStatus getModerationStatus() { return moderationStatus; }
    public boolean isPublished() { return moderationStatus == ModerationStatus.PUBLISHED; }
    public boolean isResubmittable() { return moderationStatus.allowsResubmission(); }
    public long getVersion() { return version; }
    public Long getSubmitterId() { return submitterId; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public Long getDecidedBy() { return decidedBy; }
    public String getDecisionReason() { return decisionReason; }

    public void resubmit() {
        moderationStatus = ModerationStatus.PENDING;
        submittedAt = Instant.now();
    }

    public void recordDecision(ModerationStatus status, long moderator, String reason) {
        moderationStatus = status;
        decidedBy = moderator;
        decidedAt = Instant.now();
        decisionReason = reason;
        if (status == ModerationStatus.PENDING) {
            submittedAt = decidedAt;
        }
    }
}
