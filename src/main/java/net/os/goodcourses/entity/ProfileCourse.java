package net.os.goodcourses.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;

@Entity
@Table(name = "course_profile")
public class ProfileCourse {
    @Embeddable
    public record Id(@Column(name = "course_id") Long courseId,
                     @Column(name = "profile_id") Long profileId) implements Serializable {}

    @EmbeddedId
    private Id id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", insertable = false, updatable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", insertable = false, updatable = false)
    private Profile profile;

    @Column(nullable = false)
    private BigDecimal amount = BigDecimal.ONE;

    protected ProfileCourse() {}

    public ProfileCourse(Profile profile, Course course) {
        this.profile = profile;
        this.course = course;
        this.id = new Id(course.getId(), profile.getId());
    }
}
