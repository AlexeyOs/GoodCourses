package net.os.goodcourses.service.impl;

import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.FeedBack;
import net.os.goodcourses.entity.FeedbackRevision;
import net.os.goodcourses.exception.DuplicateFeedbackException;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.exception.ResourceNotFoundException;
import net.os.goodcourses.form.FeedbackForm;
import net.os.goodcourses.model.CourseRatingSummary;
import net.os.goodcourses.repository.projection.CourseRatingProjection;
import net.os.goodcourses.repository.projection.PublicCourseHeader;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.repository.storage.FeedBackRepository;
import net.os.goodcourses.service.FeedbackService;
import net.os.goodcourses.util.SecurityUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class FeedbackServiceImpl implements FeedbackService {
    private final FeedBackRepository reviews;
    private final CourseRepository courses;

    public FeedbackServiceImpl(FeedBackRepository reviews, CourseRepository courses) {
        this.reviews = reviews;
        this.courses = courses;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CourseCard readCard(long courseId, Pageable pageable) {
        PublicCourseHeader course = courses.findPublishedById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Курс не найден"));
        Page<FeedbackRevision> published = reviews.publishedForCourse(courseId, pageable);
        CourseRatingProjection totals = reviews.findRatingSummaryByCourseId(courseId);
        CourseRatingSummary rating = new CourseRatingSummary(totals.getAverage(), totals.getCount());
        Long viewer = SecurityUtil.getCurrentIdProfile();
        return new CourseCard(course, published, rating,
                viewer != null && reviews.existsByCourseIdAndProfileId(courseId, viewer));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FeedBack> findMyReviews(Pageable pageable) {
        return reviews.findAllByProfileIdOrderByStartDateDescIdDesc(ownerId(), pageable);
    }

    @Override
    @Transactional
    public void create(long courseId, FeedbackForm form) {
        long owner = ownerId();
        form.validateContent();
        if (reviews.lockProfile(owner).isEmpty()) {
            throw new ResourceNotFoundException("Профиль не найден");
        }
        courses.lockById(courseId).filter(Course::isPublished)
                .orElseThrow(() -> new ResourceNotFoundException("Курс не найден"));
        long id = reviews.nextFeedbackId();
        long revision = reviews.nextRevisionId();
        if (reviews.insertParent(id, courseId, owner, revision) == 0) {
            throw new DuplicateFeedbackException("Вы уже оставили отзыв на этот курс");
        }
        reviews.insertRevision(revision, id, owner, "AUTHOR", form.getDescription().strip(), form.getRating());
    }

    @Override
    @Transactional(readOnly = true)
    public FeedBack findOwned(long feedbackId) {
        return reviews.findByIdAndProfileId(feedbackId, ownerId()).orElseThrow(FeedbackServiceImpl::missing);
    }

    @Override
    @Transactional
    public void update(long feedbackId, long expectedVersion, FeedbackForm form) {
        long owner = ownerId();
        FeedBack feedback = reviews.lockOwned(feedbackId, owner).orElseThrow(FeedbackServiceImpl::missing);
        checkVersion(feedback, expectedVersion);
        form.validateContent();
        long revision = reviews.nextRevisionId();
        reviews.insertRevision(revision, feedbackId, owner, "AUTHOR", form.getDescription().strip(), form.getRating());
        feedback.submit(reviews.revision(revision), Instant.now());
    }

    @Override
    @Transactional
    public void delete(long feedbackId, long expectedVersion) {
        FeedBack feedback = reviews.lockOwned(feedbackId, ownerId()).orElseThrow(FeedbackServiceImpl::missing);
        checkVersion(feedback, expectedVersion);
        reviews.delete(feedback);
    }

    static void checkVersion(FeedBack feedback, long expectedVersion) {
        if (feedback.getVersion() != expectedVersion) {
            throw new ModerationConflictException("Данные изменились. Откройте актуальную карточку.");
        }
    }

    static ResourceNotFoundException missing() {
        return new ResourceNotFoundException("Отзыв не найден");
    }

    private long ownerId() {
        Long id = SecurityUtil.getCurrentIdProfile();
        if (id == null) {
            throw new AccessDeniedException("Требуется вход");
        }
        return id;
    }
}
