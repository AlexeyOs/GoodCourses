package net.os.goodcourses.service;

import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.FeedBack;
import net.os.goodcourses.entity.FeedbackRevision;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.exception.DuplicateFeedbackException;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.exception.ResourceNotFoundException;
import net.os.goodcourses.form.FeedbackForm;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.repository.projection.CourseRatingProjection;
import net.os.goodcourses.repository.projection.PublicCourseHeader;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.repository.storage.FeedBackRepository;
import net.os.goodcourses.service.impl.FeedbackServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceImplTest {
    private static final long OWNER = 10, COURSE = 20, REVIEW = 30, REVISION = 40;
    private static final PageRequest PAGE = PageRequest.of(0, 10);
    @Mock FeedBackRepository reviews;
    @Mock CourseRepository courses;
    private FeedbackService service;

    @BeforeEach void setUp() {
        service = new FeedbackServiceImpl(reviews, courses);
    }

    @AfterEach void logout() {
        SecurityContextHolder.clearContext();
    }

    private void login() {
        CurrentProfile principal = mock(CurrentProfile.class);
        when(principal.getId()).thenReturn(OWNER);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
    }

    private Course course(boolean published) {
        Course course = mock(Course.class);
        when(course.isPublished()).thenReturn(published);
        return course;
    }

    private void allowCreate() {
        login();
        when(reviews.lockProfile(OWNER)).thenReturn(Optional.of(OWNER));
        Course published = course(true);
        when(courses.lockById(COURSE)).thenReturn(Optional.of(published));
        when(reviews.nextRevisionId()).thenReturn(REVISION);
        when(reviews.nextFeedbackId()).thenReturn(REVIEW);
    }

    @Test void createsOneAuthorRevisionWithoutPublishingIt() {
        allowCreate();
        when(reviews.insertParent(REVIEW, COURSE, OWNER, REVISION)).thenReturn(1);
        service.create(COURSE, new FeedbackForm("  Хороший курс  ", 5));
        verify(reviews).insertRevision(REVISION, REVIEW, OWNER, "AUTHOR", "Хороший курс", 5);
        verify(reviews, never()).recordDecision(anyLong(), anyLong(), any(), anyLong(), any(), any());
    }

    @Test void rejectsAnExistingPairWithoutWritingAnotherRevision() {
        allowCreate();
        when(reviews.insertParent(REVIEW, COURSE, OWNER, REVISION)).thenReturn(0);
        assertThrows(DuplicateFeedbackException.class,
                () -> service.create(COURSE, new FeedbackForm("Ещё раз", 4)));
        verify(reviews, never()).insertRevision(anyLong(), anyLong(), anyLong(), any(), any(), anyInt());
    }

    @Test void preservesOtherIntegrityErrors() {
        allowCreate();
        when(reviews.insertParent(REVIEW, COURSE, OWNER, REVISION))
                .thenThrow(new DataIntegrityViolationException("other constraint"));
        assertThrows(DataIntegrityViolationException.class,
                () -> service.create(COURSE, new FeedbackForm("Отзыв", 4)));
    }

    @Test void cannotCreateOnHiddenOrMissingCourse() {
        login();
        when(reviews.lockProfile(OWNER)).thenReturn(Optional.of(OWNER));
        Course hidden = course(false);
        when(courses.lockById(COURSE)).thenReturn(Optional.of(hidden), Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.create(COURSE, new FeedbackForm("Текст", 5)));
        assertThrows(ResourceNotFoundException.class, () -> service.create(COURSE, new FeedbackForm("Текст", 5)));
        verify(reviews, never()).nextFeedbackId();
    }

    @Test void cannotCreateFromMissingProfile() {
        login();
        assertThrows(ResourceNotFoundException.class, () -> service.create(COURSE, new FeedbackForm("Текст", 5)));
        verifyNoInteractions(courses);
    }

    @Test void rejectsInvalidTextAndRatingBeforeWriting() {
        login();
        for (FeedbackForm invalid : List.of(new FeedbackForm(" ", 5), new FeedbackForm("a".repeat(2001), 5),
                new FeedbackForm("Текст", 0), new FeedbackForm("Текст", 6), new FeedbackForm("Текст", null))) {
            assertThrows(IllegalArgumentException.class, () -> service.create(COURSE, invalid));
        }
        verifyNoInteractions(reviews, courses);
    }

    @Test void listsAndReadsOnlyTheAuthenticatedOwnersReviews() {
        login();
        FeedBack own = new FeedBack();
        when(reviews.findByIdAndProfileId(REVIEW, OWNER)).thenReturn(Optional.of(own));
        when(reviews.findAllByProfileIdOrderByStartDateDescIdDesc(OWNER, PAGE)).thenReturn(Page.empty());
        assertSame(own, service.findOwned(REVIEW));
        assertTrue(service.findMyReviews(PAGE).isEmpty());
    }

    @Test void otherOwnersReviewCannotBeReadEditedOrDeleted() {
        login();
        assertThrows(ResourceNotFoundException.class, () -> service.findOwned(REVIEW));
        assertThrows(ResourceNotFoundException.class, () -> service.update(REVIEW, 0, new FeedbackForm("Текст", 1)));
        assertThrows(ResourceNotFoundException.class, () -> service.delete(REVIEW, 0));
        verify(reviews, never()).delete(any());
    }

    @Test void guestCannotListPrivateReviewsOrCreateAReview() {
        assertThrows(AccessDeniedException.class, () -> service.findMyReviews(PAGE));
        assertThrows(AccessDeniedException.class, () -> service.create(COURSE, new FeedbackForm("Текст", 5)));
        verifyNoInteractions(reviews, courses);
    }

    @Test void authorEditCreatesAPendingRevisionAndPreservesThePublishedOne() {
        login();
        FeedBack review = new FeedBack();
        FeedbackRevision previous = new FeedbackRevision();
        FeedbackRevision next = new FeedbackRevision();
        ReflectionTestUtils.setField(review, "publishedRevision", previous);
        when(reviews.lockOwned(REVIEW, OWNER)).thenReturn(Optional.of(review));
        when(reviews.nextRevisionId()).thenReturn(REVISION);
        when(reviews.revision(REVISION)).thenReturn(next);
        service.update(REVIEW, 0, new FeedbackForm(" Новый текст ", 2));
        assertSame(next, review.getProposedRevision());
        assertSame(previous, review.getPublishedRevision());
        assertEquals(ModerationStatus.PENDING, review.getModerationStatus());
        assertNotNull(review.getLastUpdate());
        verify(reviews).insertRevision(REVISION, REVIEW, OWNER, "AUTHOR", "Новый текст", 2);
    }

    @Test void staleOwnerEditOrDeletionCannotChangeTheRecord() {
        login();
        when(reviews.lockOwned(REVIEW, OWNER)).thenReturn(Optional.of(new FeedBack()));
        assertThrows(ModerationConflictException.class, () -> service.update(REVIEW, 99, new FeedbackForm("Текст", 1)));
        assertThrows(ModerationConflictException.class, () -> service.delete(REVIEW, 99));
        verify(reviews, never()).nextRevisionId();
        verify(reviews, never()).delete(any());
    }

    @Test void currentOwnerCanDeleteTheParent() {
        login();
        FeedBack review = new FeedBack();
        when(reviews.lockOwned(REVIEW, OWNER)).thenReturn(Optional.of(review));
        service.delete(REVIEW, 0);
        verify(reviews).delete(review);
    }

    @Test void publicCardSelectsPublishedRevisionsAndChecksOwnershipIndependently() {
        login();
        PublicCourseHeader header = mock(PublicCourseHeader.class);
        when(courses.findPublishedById(COURSE)).thenReturn(Optional.of(header));
        when(reviews.publishedForCourse(COURSE, PAGE)).thenReturn(Page.empty());
        CourseRatingProjection totals = mock(CourseRatingProjection.class);
        when(reviews.findRatingSummaryByCourseId(COURSE)).thenReturn(totals);
        when(totals.getAverage()).thenReturn(null);
        when(totals.getCount()).thenReturn(0L);
        when(reviews.existsByCourseIdAndProfileId(COURSE, OWNER)).thenReturn(true);
        FeedbackService.CourseCard card = service.readCard(COURSE, PAGE);
        assertTrue(card.reviews().isEmpty());
        assertTrue(card.hasReview());
        assertNull(card.rating().getAverage());
        assertEquals(0, card.rating().getCount());
    }
}
