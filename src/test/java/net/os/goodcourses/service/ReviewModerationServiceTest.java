package net.os.goodcourses.service;

import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.FeedBack;
import net.os.goodcourses.entity.FeedbackRevision;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.form.FeedbackForm;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.repository.storage.FeedBackRepository;
import net.os.goodcourses.service.impl.ReviewModerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewModerationServiceTest {
    private static final long REVIEW = 1, COURSE = 2, MODERATOR = 3;
    private static final long CURRENT = 10, PROPOSED = 11, CORRECTED = 12;
    @Mock FeedBackRepository reviews;
    @Mock CourseRepository courses;
    @Mock AdminAccess access;
    private final FeedBack review = new FeedBack();
    private final Course course = new Course();
    private final FeedbackRevision previous = revision(CURRENT);
    private final FeedbackRevision proposed = revision(PROPOSED);
    private ReviewModerationService moderation;

    @BeforeEach void prepare() {
        moderation = new ReviewModerationService(access, reviews, courses);
        ReflectionTestUtils.setField(review, "moderationStatus", ModerationStatus.PENDING);
        ReflectionTestUtils.setField(review, "proposedRevision", proposed);
        ReflectionTestUtils.setField(review, "publishedRevision", previous);
        ReflectionTestUtils.setField(course, "moderationStatus", ModerationStatus.PUBLISHED);
        when(access.requireModerator()).thenReturn(MODERATOR);
        when(reviews.findCourseId(REVIEW)).thenReturn(Optional.of(COURSE));
        when(courses.lockById(COURSE)).thenReturn(Optional.of(course));
        when(reviews.lockById(REVIEW)).thenReturn(Optional.of(review));
    }

    private static FeedbackRevision revision(long id) {
        FeedbackRevision rev = new FeedbackRevision();
        ReflectionTestUtils.setField(rev, "id", id);
        return rev;
    }

    @Test void publishRecordsOneDecisionAndAuditForTheExactRevision() {
        moderation.decide(REVIEW, "publish", 0, PROPOSED, null, null);
        assertSame(proposed, review.getPublishedRevision());
        assertSame(proposed, review.getProposedRevision());
        verify(reviews).recordDecision(REVIEW, PROPOSED, PROPOSED, MODERATOR, "publish", null);
        verify(reviews).recordAudit(MODERATOR, REVIEW, "publish");
    }

    @Test void editingCreatesDistinctRevisionAndRetainsTheReviewedId() {
        FeedbackRevision corrected = revision(CORRECTED);
        when(reviews.nextRevisionId()).thenReturn(CORRECTED);
        when(reviews.revision(CORRECTED)).thenReturn(corrected);
        moderation.decide(REVIEW, "edit-and-publish", 0, PROPOSED, new FeedbackForm(" Правка ", 2), null);
        verify(reviews).insertRevision(CORRECTED, REVIEW, MODERATOR, "MODERATOR", "Правка", 2);
        verify(reviews).recordDecision(REVIEW, PROPOSED, CORRECTED, MODERATOR, "edit-and-publish", null);
        assertSame(corrected, review.getPublishedRevision());
        assertEquals(ModerationStatus.PUBLISHED, review.getModerationStatus());
    }

    @Test void returnPreservesPublishedTextAndRequiresReason() {
        assertThrows(IllegalArgumentException.class,
                () -> moderation.decide(REVIEW, "return", 0, PROPOSED, null, " "));
        moderation.decide(REVIEW, "return", 0, PROPOSED, null, " Уточните формулировку ");
        assertEquals("Уточните формулировку", review.getDecisionReason());
        assertSame(previous, review.getPublishedRevision());
        assertEquals(ModerationStatus.CHANGES_REQUESTED, review.getModerationStatus());
        verify(reviews).recordDecision(REVIEW, PROPOSED, null, MODERATOR, "return", "Уточните формулировку");
    }

    @Test void removalClosesPendingCorrectionButPreservesItsTextForTheOwner() {
        moderation.decide(REVIEW, "unpublish", 0, CURRENT, null, "Устарело");
        assertSame(proposed, review.getProposedRevision());
        assertNull(review.getPublishedRevision());
        assertEquals(ModerationStatus.UNPUBLISHED, review.getModerationStatus());
        assertThrows(ModerationConflictException.class,
                () -> moderation.decide(REVIEW, "publish", 0, PROPOSED, null, null));
        verify(reviews).recordAudit(MODERATOR, REVIEW, "unpublish");
    }

    @Test void staleFormWrongRevisionAndHiddenCourseCannotPublish() {
        assertThrows(ModerationConflictException.class,
                () -> moderation.decide(REVIEW, "publish", 1, PROPOSED, null, null));
        assertThrows(ModerationConflictException.class,
                () -> moderation.decide(REVIEW, "publish", 0, CURRENT, null, null));
        ReflectionTestUtils.setField(course, "moderationStatus", ModerationStatus.UNPUBLISHED);
        assertThrows(ModerationConflictException.class,
                () -> moderation.decide(REVIEW, "publish", 0, PROPOSED, null, null));
        verify(reviews, never()).recordAudit(anyLong(), anyLong(), any());
        assertSame(previous, review.getPublishedRevision());
    }
}
