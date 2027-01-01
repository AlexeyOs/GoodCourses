package net.os.goodcourses.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.Profile;
import net.os.goodcourses.entity.ProfileCourse;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.repository.storage.ProfileCourseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ProfileCoursesTest {
    private final ProfileCourseRepository links = mock(ProfileCourseRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final EntityManager entities = mock(EntityManager.class);
    private final ProfileCourses service = new ProfileCourses(links, courses, entities);
    private final ProfileCourses.Snapshot snapshot = new ProfileCourses.Snapshot(1, Map.of(2L, true, 3L, false));

    @BeforeEach
    void owner() {
        Profile profile = new Profile();
        profile.setId(1L);
        when(entities.find(Profile.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(profile);
    }

    @Test
    void repeatSaveKeepsAmountsAndUnseenMemberships() {
        when(links.selectedIds(1)).thenReturn(List.of(2L, 4L));
        service.save(1, snapshot, Set.of(2L));
        verify(links, never()).deleteById(any());
        verify(entities, never()).persist(any());
    }

    @Test
    void removesOnlyAnExplicitlyUncheckedVisibleMembership() {
        when(links.selectedIds(1)).thenReturn(List.of(2L, 4L));
        Course published = mock(Course.class);
        when(published.isPublished()).thenReturn(true);
        when(courses.lockById(2)).thenReturn(Optional.of(published));
        service.save(1, snapshot, Set.of());
        verify(links).deleteById(new ProfileCourse.Id(2L, 1L));
        verify(links, never()).deleteById(new ProfileCourse.Id(4L, 1L));
    }

    @Test
    void rejectsSelectionsFromAnotherFormAndIfVisibilityOrSelectionChanged() {
        assertThrows(ModerationConflictException.class, () -> service.save(2, snapshot, Set.of(2L)));
        assertThrows(ModerationConflictException.class, () -> service.save(1, snapshot, Set.of(4L)));
        when(links.selectedIds(1)).thenReturn(List.of(2L));
        when(courses.lockById(2)).thenReturn(Optional.of(mock(Course.class)));
        assertThrows(ModerationConflictException.class, () -> service.save(1, snapshot, Set.of()));
        when(links.selectedIds(1)).thenReturn(List.of());
        assertThrows(ModerationConflictException.class, () -> service.save(1, snapshot, Set.of(2L)));
        verify(links, never()).deleteById(any());
    }
}
