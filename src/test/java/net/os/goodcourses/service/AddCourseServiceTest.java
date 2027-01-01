package net.os.goodcourses.service;

import net.os.goodcourses.entity.Course;
import net.os.goodcourses.entity.Profile;
import net.os.goodcourses.exception.ModerationConflictException;
import net.os.goodcourses.exception.ResourceNotFoundException;
import net.os.goodcourses.form.CourseForm;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.repository.storage.CourseRepository;
import net.os.goodcourses.service.impl.AddCourseServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AddCourseServiceTest {
    private final CourseRepository repository = Mockito.mock(CourseRepository.class);
    private final AddCourseService service = new AddCourseServiceImpl(repository);
    private final UUID key = UUID.randomUUID();
    private final CourseForm form = new CourseForm();

    @BeforeEach
    void prepare() {
        Profile profile = new Profile();
        profile.setId(17L);
        profile.setUid("owner");
        CurrentProfile principal = new CurrentProfile(profile);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
        form.setPlatform("Platform");
        form.setAuthor("Author");
        form.setSubjectOfStudy("Topic");
        form.setLink(" https://example.org/course ");
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsSubmittedCourseWithSessionOwnerAndIssuedKey() {
        Course course = new Course();
        course.setId(27L);
        when(repository.findBySubmitterIdAndSubmissionKey(17L, key))
                .thenReturn(Optional.empty()).thenReturn(Optional.of(course));

        assertEquals(27L, service.submit(form, key, true));
        verify(repository).insertSubmission(17L, key, "Platform", "Author", "Topic", "https://example.org/course");
    }

    @Test
    void repeatReturnsExistingSubmissionEvenAfterSessionConsumedItsKey() {
        Course course = new Course();
        course.setId(27L);
        when(repository.findBySubmitterIdAndSubmissionKey(17L, key)).thenReturn(Optional.of(course));
        assertEquals(27L, service.submit(form, key, false));
        verify(repository, never()).insertSubmission(anyLong(), any(), any(), any(), any(), any());
    }

    @Test
    void unusedKeyMustHaveBeenIssuedByServer() {
        assertThrows(ModerationConflictException.class, () -> service.submit(form, key, false));
        verify(repository, never()).insertSubmission(anyLong(), any(), any(), any(), any(), any());
    }

    @Test
    void editUsesTheCurrentOwnerAndCourseVersion() {
        assertThrows(ResourceNotFoundException.class, () -> service.resubmit(29L, 0, form));
        verify(repository).lockByIdAndSubmitterId(29L, 17L);
        Course returned = new Course();
        returned.recordDecision(net.os.goodcourses.entity.ModerationStatus.CHANGES_REQUESTED, 18L, "Причина");
        when(repository.lockByIdAndSubmitterId(29L, 17L)).thenReturn(Optional.of(returned));
        assertThrows(ModerationConflictException.class, () -> service.resubmit(29L, 8, form));
        service.resubmit(29L, 0, form);
        assertEquals(net.os.goodcourses.entity.ModerationStatus.PENDING, returned.getModerationStatus());
        assertEquals("Topic", returned.getSubjectOfStudy());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/course", "//example.org/course", "ftp://example.org/course",
            "https:/course", "https://user@example.org/course"})
    void rejectsInvalidOrUnsupportedLinks(String link) {
        form.setLink(link);
        var error = assertThrows(CourseForm.Invalid.class, () -> service.submit(form, key, true));
        assertTrue(error.getErrors().containsKey("link"));
        verify(repository, never()).insertSubmission(anyLong(), any(), any(), any(), any(), any());
    }
}
