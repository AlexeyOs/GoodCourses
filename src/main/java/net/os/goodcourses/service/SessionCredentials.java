package net.os.goodcourses.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;

import net.os.goodcourses.model.CurrentProfile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.rememberme.RememberMeAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionCredentials {
    private final JdbcTemplate jdbc;
    private final UserDetailsService users;

    public SessionCredentials(DataSource dataSource, UserDetailsService users) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.users = users;
    }

    public boolean exists(long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists (select 1 from profile where id = ?)", Boolean.class, id));
    }

    public boolean isCurrent(CurrentProfile profile) {
        return profile.getSessionVersion() != null && Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists (select 1 from profile where id = ? and session_version = ?)",
                Boolean.class, profile.getId(), profile.getSessionVersion()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean lockCurrent(CurrentProfile profile) {
        return profile.getSessionVersion() != null && !jdbc.queryForList(
                "select id from profile where id = ? and session_version = ? for share",
                Long.class, profile.getId(), profile.getSessionVersion()).isEmpty();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void revoke(long profileId, String uid) {
        jdbc.update("update profile set session_version = session_version + 1 where id = ?", profileId);
        jdbc.update("delete from persistent_logins where username = ?", uid);
    }

    @Transactional
    public boolean issue(CurrentProfile profile, String series, String token) {
        if (!lockCurrent(profile)) {
            return false;
        }
        jdbc.update("""
                insert into persistent_logins (username, series, token, last_used, session_version)
                values (?, ?, ?, current_timestamp, ?)
                """, profile.getUsername(), series, token, profile.getSessionVersion());
        return true;
    }

    @Transactional(noRollbackFor = RememberMeAuthenticationException.class)
    public CurrentProfile rotate(String series, String presented, String replacement, int validitySeconds) {
        List<String> owners = jdbc.queryForList(
                "select username from persistent_logins where series = ?", String.class, series);
        if (owners.isEmpty()) {
            throw expired();
        }
        String uid = owners.getFirst();
        // Reset, issuance and rotation always lock the profile before the persistent token.
        List<Long> versions = jdbc.queryForList(
                "select session_version from profile where uid = ? for update", Long.class, uid);
        if (versions.isEmpty()) {
            throw expired();
        }
        long version = versions.getFirst();
        List<String> tokens = jdbc.queryForList("""
                select token from persistent_logins
                 where series = ? and username = ? and session_version = ?
                   and last_used > current_timestamp - (? * interval '1 second') for update
                """, String.class, series, uid, version, validitySeconds);
        if (tokens.isEmpty()) {
            throw expired();
        }
        if (!MessageDigest.isEqual(tokens.getFirst().getBytes(StandardCharsets.US_ASCII),
                presented.getBytes(StandardCharsets.US_ASCII))) {
            jdbc.update("delete from persistent_logins where username = ? and session_version = ?", uid, version);
            throw expired();
        }
        CurrentProfile profile = (CurrentProfile) users.loadUserByUsername(uid);
        if (!uid.equals(profile.getUsername()) || !Objects.equals(version, profile.getSessionVersion())) {
            throw expired();
        }
        jdbc.update("update persistent_logins set token = ?, last_used = current_timestamp where series = ?",
                replacement, series);
        profile.eraseCredentials();
        return profile;
    }

    public void forget(CurrentProfile profile) {
        jdbc.update("delete from persistent_logins where username = ? and session_version = ?",
                profile.getUsername(), profile.getSessionVersion());
    }

    private static RememberMeAuthenticationException expired() {
        return new RememberMeAuthenticationException("Требуется вход по паролю");
    }
}
