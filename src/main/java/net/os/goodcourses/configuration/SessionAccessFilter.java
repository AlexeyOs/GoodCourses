package net.os.goodcourses.configuration;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.service.AdminAccess;
import net.os.goodcourses.service.SessionCredentials;
import net.os.goodcourses.util.SecurityUtil;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

final class SessionAccessFilter extends OncePerRequestFilter {
    static final RequestMatcher COURSES = PathPatternRequestMatcher.pathPattern("/admin/courses/**");
    static final RequestMatcher REVIEWS = PathPatternRequestMatcher.pathPattern("/admin/reviews/**");
    static final RequestMatcher MODERATION = new OrRequestMatcher(COURSES, REVIEWS);
    static final RequestMatcher CONFIRM = PathPatternRequestMatcher.pathPattern("/admin/confirm-password");
    private final SessionCredentials sessions;
    private final AdminAccess admin;
    private final SecurityContextRepository contexts;
    private final CookieClearingLogoutHandler clearCookies = new CookieClearingLogoutHandler("JSESSIONID", "remember-me");

    SessionAccessFilter(SessionCredentials sessions, AdminAccess admin, SecurityContextRepository contexts) {
        this.sessions = sessions;
        this.admin = admin;
        this.contexts = contexts;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        CurrentProfile principal = SecurityUtil.getCurrentProfile();
        if (principal != null && !sessions.isCurrent(principal)) {
            contexts.saveContext(SecurityContextHolder.createEmptyContext(), req, res);
            SecurityContextHolder.clearContext();
            HttpSession previous = req.getSession(false);
            if (previous != null) {
                previous.invalidate();
            }
            clearCookies.logout(req, res, null);
            principal = null;
        }
        boolean assigned = principal != null && admin.isAssigned();
        req.setAttribute("moderatorAssigned", assigned);
        if (principal != null && (MODERATION.matches(req) || CONFIRM.matches(req))) {
            if (!assigned) {
                res.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            if (MODERATION.matches(req) && !admin.hasPasswordAuthentication()) {
                // Never save a POST or accept a URL from the password form.
                String destination = COURSES.matches(req) ? "/admin/courses" : "/admin/reviews";
                if ("GET".equals(req.getMethod())) {
                    String path = req.getRequestURI().substring(req.getContextPath().length());
                    if (path.matches("/admin/(courses|reviews)(/[0-9]+)?")) {
                        destination = path;
                    }
                }
                req.getSession().setAttribute(SecurityUtil.MODERATOR_RETURN_TO, destination);
                res.sendRedirect(req.getContextPath() + "/admin/confirm-password");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
