package net.os.goodcourses.service;

import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.ModerationStatus;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.form.CourseForm;
import net.os.goodcourses.repository.storage.CourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseModerationServiceTest {
    private final AdminAccess access = mock(AdminAccess.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final CourseModerationService service = new CourseModerationService(courses, access);
    private final Course course = new Course();

    @BeforeEach
    void setUp() {
        course.setId(2L);
        course.setSubjectOfStudy("Тестирование");
        course.setLink("https://example.org/course");
        when(access.requireModerator()).thenReturn(4L);
        when(courses.lockById(2L)).thenReturn(Optional.of(course));
    }

    @Test
    void publishesCorrectionAndUnpublishesWithReason() {
        CourseForm corrected = new CourseForm(course);
        corrected.setSubjectOfStudy("Модульное тестирование");
        service.decide(2L, 0, "edit-and-publish", corrected, null);
        assertTrue(course.isPublished());
        assertEquals("Модульное тестирование", course.getSubjectOfStudy());
        assertEquals(4L, course.getDecidedBy());
        assertThrows(CourseForm.Invalid.class, () -> service.decide(2L, 0, "unpublish", null, " "));
        assertTrue(course.isPublished());
        service.decide(2L, 0, "unpublish", null, "  Устарел  ");
        assertFalse(course.isPublished());
        assertEquals("Устарел", course.getDecisionReason());
        // No submitter is known for this historical record.
        service.decide(2L, 0, "requeue", null, null);
        assertEquals(ModerationStatus.PENDING, course.getModerationStatus());
    }

    @Test
    void returnRequiresReasonAndRejectsStaleDecisions() {
        assertThrows(CourseForm.Invalid.class,
                () -> service.decide(2L, 0, "return", null, "x".repeat(1001)));
        service.decide(2L, 0, "return", null, "Уточните площадку");
        assertEquals(ModerationStatus.CHANGES_REQUESTED, course.getModerationStatus());
        assertThrows(ModerationConflictException.class, () -> service.decide(2L, 0, "publish", null, null));
        assertThrows(ModerationConflictException.class, () -> service.decide(2L, 3, "requeue", null, null));
        assertEquals("Уточните площадку", course.getDecisionReason());
    }

    @Test
    void ordinaryUserCannotActThroughService() {
        when(access.requireModerator()).thenThrow(new AccessDeniedException("Нет доступа"));
        assertThrows(AccessDeniedException.class, () -> service.decide(2L, 0, "publish", null, null));
        verify(courses, never()).lockById(anyLong());
        assertFalse(course.isPublished());
    }
}
