package net.os.goodcourses.service;

import net.os.goodcourses.entity.Profile;
import net.os.goodcourses.model.CurrentProfile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminAccessTest {
    private final SessionCredentials sessions = mock(SessionCredentials.class);
    private final UserDetailsService users = mock(UserDetailsService.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void invalidConfigurationStaysClosedEvenIfIdIsCreatedLater() {
        login(42L);
        for (String invalid : new String[]{"", "broken", "-1", "0", "42"}) {
            AdminAccess access = new AdminAccess(invalid, sessions, users, encoder);
            when(sessions.exists(42)).thenReturn(true);
            assertFalse(access.isAssigned());
            assertThrows(AccessDeniedException.class, access::requireModerator);
            when(sessions.exists(42)).thenReturn(false);
        }
    }

    @Test
    void applyingNewAssignmentAndRevokingVersionTakeEffectOnExistingLogin() {
        CurrentProfile principal = login(42L);
        when(sessions.exists(42)).thenReturn(true);
        when(sessions.exists(15)).thenReturn(true);
        when(sessions.lockCurrent(principal)).thenReturn(true, false);
        AdminAccess original = new AdminAccess("42", sessions, users, encoder);
        assertEquals(42L, original.requireModerator());
        assertThrows(AccessDeniedException.class, original::requireModerator);
        AdminAccess replacement = new AdminAccess("15", sessions, users, encoder);
        assertFalse(replacement.isAssigned());
        assertThrows(AccessDeniedException.class, replacement::requireModeratorRead);
    }

    private CurrentProfile login(long id) {
        Profile profile = new Profile();
        profile.setId(id);
        profile.setUid("test-user");
        profile.setFirstName("Test");
        profile.setLastName("User");
        CurrentProfile principal = new CurrentProfile(profile);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
        return principal;
    }
}
