package net.os.goodcourses.service;

import java.util.Objects;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.util.SecurityUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAccess {
    private static final Logger LOG = LoggerFactory.getLogger(AdminAccess.class);
    private final Long moderatorId;
    private final SessionCredentials sessions;
    private final UserDetailsService users;
    private final PasswordEncoder encoder;

    public AdminAccess(@Value("${COURSE_MODERATOR_PROFILE_ID:}") String setting, SessionCredentials sessions,
                       UserDetailsService users, PasswordEncoder encoder) {
        this.sessions = sessions;
        this.users = users;
        this.encoder = encoder;
        this.moderatorId = configuredId(setting);
    }

    private Long configuredId(String setting) {
        if (setting == null || setting.isBlank()) {
            return null;
        }
        try {
            long id = Long.parseLong(setting.trim());
            if (id > 0 && sessions.exists(id)) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // Report invalid and missing profiles without exposing configuration values.
        }
        LOG.error("COURSE_MODERATOR_PROFILE_ID must identify an existing profile; moderation is disabled");
        return null;
    }

    public boolean isAssigned() {
        return moderatorId != null && moderatorId.equals(SecurityUtil.getCurrentIdProfile());
    }

    public boolean hasPasswordAuthentication() {
        return isAssigned() && SecurityContextHolder.getContext().getAuthentication()
                instanceof UsernamePasswordAuthenticationToken token && token.isAuthenticated();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long requireModerator() {
        CurrentProfile principal = SecurityUtil.getCurrentProfile();
        if (!hasPasswordAuthentication() || !sessions.lockCurrent(principal)) {
            throw new AccessDeniedException("Требуется доступ администратора");
        }
        return principal.getId();
    }

    public long requireModeratorRead() {
        CurrentProfile principal = SecurityUtil.getCurrentProfile();
        if (!hasPasswordAuthentication() || !sessions.isCurrent(principal)) {
            throw new AccessDeniedException("Требуется доступ администратора");
        }
        return principal.getId();
    }

    @Transactional
    public CurrentProfile confirmPassword(String password) {
        CurrentProfile principal = SecurityUtil.getCurrentProfile();
        if (!isAssigned() || !sessions.lockCurrent(principal)) {
            throw new AccessDeniedException("Требуется новый вход");
        }
        CurrentProfile fresh = (CurrentProfile) users.loadUserByUsername(principal.getUsername());
        if (!Objects.equals(fresh.getId(), principal.getId())
                || !Objects.equals(fresh.getSessionVersion(), principal.getSessionVersion())
                || !encoder.matches(password, fresh.getPassword())) {
            return null;
        }
        fresh.eraseCredentials();
        return fresh;
    }
}
