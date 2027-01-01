package net.os.goodcourses.auth;

import net.os.goodcourses.configuration.SecurityConfig;
import net.os.goodcourses.entity.Profile;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.controller.AdminPasswordController;
import net.os.goodcourses.service.AdminAccess;
import net.os.goodcourses.service.SessionCredentials;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.RememberMeAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import org.springframework.security.crypto.password.PasswordEncoder;

import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = SignInSecurityTest.TestConfiguration.class)
@TestPropertySource(properties = "REMEMBER_ME_KEY=integration-test-remember-me-key")
public class SignInSecurityTest {

    @Autowired private WebApplicationContext context;
    @Autowired private UserDetailsService userDetailsService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SessionCredentials sessions;

    private MockMvc mockMvc;

    @BeforeEach
    public void setUp() {
        reset(userDetailsService);
        reset(sessions);
        mockMvc = webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    public void shouldAuthenticateWithValidCredentials() throws Exception {
        when(userDetailsService.loadUserByUsername("alex"))
                .thenReturn(new CurrentProfile(profile(5L, "alex", passwordEncoder.encode("secret"))));

        mockMvc.perform(formLogin("/sign-in-handler")
                .userParameter("uid")
                .user("alex")
                .password("secret"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/my-profile"))
                .andExpect(authenticated().withUsername("alex"));
    }

    @Test
    public void shouldRejectInvalidPassword() throws Exception {
        when(userDetailsService.loadUserByUsername("alex"))
                .thenReturn(new CurrentProfile(profile(5L, "alex", passwordEncoder.encode("secret"))));

        mockMvc.perform(formLogin("/sign-in-handler")
                .userParameter("uid")
                .user("alex")
                .password("wrong-password"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/sign-in-failed"))
                .andExpect(unauthenticated());
    }

    @Test
    public void shouldRedirectGuestFromProtectedUrlToSignIn() throws Exception {
        mockMvc.perform(get("/my-profile"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/sign-in"))
                .andExpect(unauthenticated());
    }

    @Test
    public void shouldRejectLogoutWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/sign-out").with(user("alex")))
                .andExpect(status().isForbidden());
    }

    @Test
    public void shouldLogoutOnlyWithPostAndCsrfToken() throws Exception {
        mockMvc.perform(post("/sign-out").with(user("alex")).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/courses"))
                .andExpect(unauthenticated());
    }

    @Test
    public void shouldNotLogoutViaGet() throws Exception {
        mockMvc.perform(get("/sign-out").with(user("alex")))
                .andExpect(status().isNotFound())
                .andExpect(authenticated().withUsername("alex"));
    }

    @Test
    public void shouldUseBcryptCostTwelve() {
        assertTrue(passwordEncoder.encode("Secret-123").startsWith("$2a$12$"));
    }

    @Test
    public void moderationRequiresLoginAndAssignment() throws Exception {
        mockMvc.perform(get("/admin/reviews")).andExpect(redirectedUrl("/sign-in"));
        CurrentProfile ordinary = new CurrentProfile(profile(7, "owner", "unused"));
        when(sessions.isCurrent(ordinary)).thenReturn(true);
        Authentication auth = new RememberMeAuthenticationToken("test", ordinary, ordinary.getAuthorities());
        mockMvc.perform(get("/admin/reviews").with(authentication(auth))).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/confirm-password").with(authentication(auth))).andExpect(status().isForbidden());
    }

    @Test
    public void rememberedModeratorConfirmsOnlyOwnPasswordAndRotatesSession() throws Exception {
        CurrentProfile admin = new CurrentProfile(profile(5, "alex", passwordEncoder.encode("Secret-123")));
        when(sessions.isCurrent(admin)).thenReturn(true);
        when(sessions.lockCurrent(admin)).thenReturn(true);
        when(userDetailsService.loadUserByUsername("alex")).thenReturn(admin);
        Authentication remembered = new RememberMeAuthenticationToken("test", admin, admin.getAuthorities());
        MockHttpSession session = new MockHttpSession();
        String initialId = session.getId();
        mockMvc.perform(get("/admin/reviews/42").session(session).with(authentication(remembered)))
                .andExpect(redirectedUrl("/admin/confirm-password"));
        mockMvc.perform(post("/admin/confirm-password").session(session).with(authentication(remembered)).with(csrf())
                .param("password", "wrong")).andExpect(model().attribute("passwordError", true));
        mockMvc.perform(post("/admin/confirm-password").session(session).with(authentication(remembered)).with(csrf())
                .param("password", "Secret-123")).andExpect(redirectedUrl("/admin/reviews/42"));
        assertNotEquals(initialId, session.getId());
        mockMvc.perform(get("/admin/reviews/42").session(session)).andExpect(status().isOk());
    }

    @Test
    public void rememberedModeratorCannotReplayDecisionAndResetInvalidatesPasswordSession() throws Exception {
        CurrentProfile admin = new CurrentProfile(profile(5, "alex", "unused"));
        Authentication remembered = new RememberMeAuthenticationToken("test", admin, admin.getAuthorities());
        when(sessions.isCurrent(admin)).thenReturn(true);
        mockMvc.perform(post("/admin/reviews/42/publish").with(authentication(remembered)).with(csrf()))
                .andExpect(redirectedUrl("/admin/confirm-password"));
        mockMvc.perform(post("/admin/reviews/42/publish").with(authentication(remembered)))
                .andExpect(status().isForbidden());
        when(sessions.isCurrent(admin)).thenReturn(false);
        Authentication old = UsernamePasswordAuthenticationToken.authenticated(admin, null, admin.getAuthorities());
        MockHttpSession oldSession = new MockHttpSession();
        oldSession.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(old));
        mockMvc.perform(get("/admin/reviews/42").session(oldSession))
                .andExpect(redirectedUrl("/sign-in"))
                .andExpect(cookie().maxAge("remember-me", 0));
        assertTrue(oldSession.isInvalid());
    }

    private Profile profile(long id, String uid, String password) {
        Profile profile = new Profile();
        profile.setId(id);
        profile.setFirstName("Alex");
        profile.setLastName("Smith");
        profile.setUid(uid);
        profile.setPassword(password);
        return profile;
    }

    @Configuration
    @EnableWebMvc
    @Import(SecurityConfig.class)
    static class TestConfiguration {
        @Bean SessionCredentials sessions() {
            SessionCredentials sessions = mock(SessionCredentials.class);
            when(sessions.exists(5L)).thenReturn(true);
            return sessions;
        }

        @Bean AdminAccess adminAccess(SessionCredentials sessions, UserDetailsService users, PasswordEncoder encoder) {
            return new AdminAccess("5", sessions, users, encoder);
        }

        @Bean AdminPasswordController adminPasswordController(AdminAccess access, SecurityContextRepository contexts) {
            return new AdminPasswordController(access, contexts);
        }

        @Bean
        UserDetailsService userDetailsService() {
            return mock(UserDetailsService.class);
        }

        @Bean
        ProtectedController protectedController() {
            return new ProtectedController();
        }
    }

    @RestController
    static class ProtectedController {
        @GetMapping("/my-profile")
        String profile() {
            return "profile";
        }

        @GetMapping("/admin/reviews/42")
        String review() {
            return "review";
        }
    }
}
