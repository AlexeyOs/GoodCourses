package net.os.goodcourses.auth;

import java.util.UUID;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import net.os.goodcourses.configuration.JPAConfig;
import net.os.goodcourses.entity.Profile;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.service.SessionCredentials;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.rememberme.RememberMeAuthenticationException;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = SessionCredentialsPostgresTest.Config.class)
@TestPropertySource("classpath:/test.properties")
class SessionCredentialsPostgresTest {
    @Configuration
    @Import({JPAConfig.class, SessionCredentials.class})
    static class Config {
        @Bean UserDetailsService users() { return mock(UserDetailsService.class); }
    }

    @Autowired private DataSource dataSource;
    @Autowired private PlatformTransactionManager transactions;
    @Autowired private SessionCredentials credentials;
    @Autowired private UserDetailsService users;
    private CurrentProfile principal;
    private String series;

    @BeforeEach
    void createProfile() {
        String uid = "a".repeat(64) + UUID.randomUUID().toString().replace("-", "");
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        Long id = jdbc.queryForObject("""
                insert into profile(uid, first_name, last_name, completed, password_state)
                values (?, 'Test', 'Moderator', true, 'RESET_REQUIRED') returning id
                """, Long.class, uid);
        Profile profile = new Profile();
        profile.setId(id);
        profile.setUid(uid);
        profile.setFirstName("Test");
        profile.setLastName("Moderator");
        principal = new CurrentProfile(profile);
        when(users.loadUserByUsername(uid)).thenReturn(principal);
        series = UUID.randomUUID().toString();
    }

    @AfterEach
    void removeProfile() {
        if (principal != null) {
            new JdbcTemplate(dataSource).update("delete from profile where id = ?", principal.getId());
        }
    }

    @Test
    void successfulRotationThenResetInvalidatesAllDevicesAndStalePasswordLogin() {
        assertTrue(credentials.issue(principal, series, "first"));
        assertEquals(principal.getId(), credentials.rotate(series, "first", "rotated", 600).getId());
        String anotherSeries = UUID.randomUUID().toString();
        assertTrue(credentials.issue(principal, anotherSeries, "other"));

        new TransactionTemplate(transactions).executeWithoutResult(
                tx -> credentials.revoke(principal.getId(), principal.getUsername()));

        assertFalse(credentials.isCurrent(principal));
        assertFalse(credentials.issue(principal, series, "again"));
        assertThrows(RememberMeAuthenticationException.class, () -> credentials.rotate(series, "rotated", "next", 600));
        assertThrows(RememberMeAuthenticationException.class, () -> credentials.rotate(anotherSeries, "other", "next", 600));
    }

    @Test
    void rotationThatStartsDuringResetCannotAcquireNewVersion() throws Exception {
        assertTrue(credentials.issue(principal, series, "first"));
        var resetWritten = new CountDownLatch(1);
        var allowCommit = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            Future<?> reset = workers.submit(() -> new TransactionTemplate(transactions).executeWithoutResult(tx -> {
                credentials.revoke(principal.getId(), principal.getUsername());
                resetWritten.countDown();
                try {
                    assertTrue(allowCommit.await(10, TimeUnit.SECONDS));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(ex);
                }
            }));
            try {
                assertTrue(resetWritten.await(10, TimeUnit.SECONDS));
                assertTrue(credentials.isCurrent(principal));
                JdbcTemplate observer = new JdbcTemplate(dataSource);
                var rotating = new CompletableFuture<Integer>();
                Future<?> result = workers.submit(() -> new TransactionTemplate(transactions).executeWithoutResult(tx -> {
                    rotating.complete(observer.queryForObject("select pg_backend_pid()", Integer.class));
                    assertThrows(RememberMeAuthenticationException.class,
                            () -> credentials.rotate(series, "first", "rotated", 600));
                }));
                int backend = rotating.get(10, TimeUnit.SECONDS);
                assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
                    while (!Boolean.TRUE.equals(observer.queryForObject(
                            "select cardinality(pg_blocking_pids(?)) > 0", Boolean.class, backend))) {
                        Thread.sleep(20);
                    }
                });
                allowCommit.countDown();
                result.get(10, TimeUnit.SECONDS);
            } finally {
                allowCommit.countDown();
            }
            reset.get(10, TimeUnit.SECONDS);
        }
        assertFalse(credentials.isCurrent(principal));
    }
}
