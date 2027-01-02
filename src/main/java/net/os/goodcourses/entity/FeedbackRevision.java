package net.os.goodcourses.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "feedback_revision")
public class FeedbackRevision {
    @Id
    private Long id;

    @Column(nullable = false)
    private String description;

    private Integer rating;

    public Long getId() { return id; }
    public String getDescription() { return description; }
    public Integer getRating() { return rating; }
}
