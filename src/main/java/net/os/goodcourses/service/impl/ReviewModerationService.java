package net.os.goodcourses.service.impl;

import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.FeedBack;
import net.os.goodcourses.entity.FeedbackRevision;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.form.FeedbackForm;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.repository.storage.FeedBackRepository;
import net.os.goodcourses.service.AdminAccess;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class ReviewModerationService {
    private final AdminAccess access;
    private final FeedBackRepository reviews;
    private final CourseRepository courses;

    public ReviewModerationService(AdminAccess access, FeedBackRepository reviews, CourseRepository courses) {
        this.access = access;
        this.reviews = reviews;
        this.courses = courses;
    }

    @Transactional(readOnly = true)
    public Page<FeedBack> list(String view, int page) {
        access.requireModeratorRead();
        PageRequest pagination = PageRequest.of(Math.max(0, page), 10);
        return switch (view) {
            case "published" -> reviews.publishedQueue(pagination);
            case "pending" -> reviews.queue(ModerationStatus.PENDING, pagination);
            case "changes-requested" -> reviews.queue(ModerationStatus.CHANGES_REQUESTED, pagination);
            case "unpublished" -> reviews.queue(ModerationStatus.UNPUBLISHED, pagination);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Неизвестный раздел");
        };
    }

    @Transactional(readOnly = true)
    public FeedBack get(long id) {
        access.requireModeratorRead();
        return reviews.findOneById(id).orElseThrow(FeedbackServiceImpl::missing);
    }

    @Transactional
    public void decide(long id, String action, long expectedVersion, long revisionId,
                       FeedbackForm edit, String reason) {
        long moderator = access.requireModerator();
        long courseId = reviews.findCourseId(id).orElseThrow(FeedbackServiceImpl::missing);
        Course course = courses.lockById(courseId).orElseThrow(FeedbackServiceImpl::missing);
        FeedBack feedback = reviews.lockById(id).orElseThrow(FeedbackServiceImpl::missing);
        FeedbackServiceImpl.checkVersion(feedback, expectedVersion);
        boolean pending = feedback.getModerationStatus() == ModerationStatus.PENDING;
        FeedbackRevision proposed = feedback.getProposedRevision();
        FeedbackRevision published = feedback.getPublishedRevision();
        Long accepted = null;
        String recordedReason = null;
        Instant now = Instant.now();
        switch (action) {
            case "publish" -> {
                require(pending && course.isPublished());
                requireRevision(proposed, revisionId);
                feedback.publish(proposed, false, now);
                accepted = revisionId;
            }
            case "edit-and-publish" -> {
                require(course.isPublished());
                requireRevision(pending ? proposed : published, revisionId);
                edit.validateContent();
                accepted = reviews.nextRevisionId();
                reviews.insertRevision(accepted, id, moderator, "MODERATOR",
                        edit.getDescription().strip(), edit.getRating());
                feedback.publish(reviews.revision(accepted), true, now);
            }
            case "return" -> {
                require(pending);
                requireRevision(proposed, revisionId);
                recordedReason = validateReason(reason);
                feedback.returnForChanges(recordedReason);
            }
            case "unpublish" -> {
                requireRevision(published, revisionId);
                recordedReason = validateReason(reason);
                feedback.unpublish(recordedReason);
            }
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        reviews.recordDecision(id, revisionId, accepted, moderator, action, recordedReason);
        reviews.recordAudit(moderator, id, action);
    }

    private static String validateReason(String reason) {
        if (reason == null || reason.isBlank() || reason.strip().length() > 1000) {
            throw new IllegalArgumentException("Укажите причину длиной от 1 до 1000 символов");
        }
        return reason.strip();
    }

    private static void requireRevision(FeedbackRevision revision, long expected) {
        require(revision != null && revision.getId() == expected);
    }

    private static void require(boolean allowed) {
        if (!allowed) {
            throw new ModerationConflictException("Действие недоступно. Откройте актуальную карточку.");
        }
    }
}
