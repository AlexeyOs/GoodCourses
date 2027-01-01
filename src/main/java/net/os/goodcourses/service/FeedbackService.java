package net.os.goodcourses.service;

import net.os.goodcourses.entity.FeedBack;
import net.os.goodcourses.entity.FeedbackRevision;
import net.os.goodcourses.form.FeedbackForm;
import net.os.goodcourses.model.CourseRatingSummary;
import net.os.goodcourses.repository.projection.PublicCourseHeader;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface FeedbackService {
    record CourseCard(PublicCourseHeader course, Page<FeedbackRevision> reviews,
                      CourseRatingSummary rating, boolean hasReview) {}

    CourseCard readCard(long courseId, Pageable pageable);
    Page<FeedBack> findMyReviews(Pageable pageable);
    void create(long courseId, FeedbackForm form);
    FeedBack findOwned(long feedbackId);
    void update(long feedbackId, long expectedVersion, FeedbackForm form);
    void delete(long feedbackId, long expectedVersion);
}
