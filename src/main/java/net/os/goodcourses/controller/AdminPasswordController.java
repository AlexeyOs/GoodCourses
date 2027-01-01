package net.os.goodcourses.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.service.AdminAccess;
import net.os.goodcourses.util.SecurityUtil;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdminPasswordController {
    private final AdminAccess access;
    private final SecurityContextRepository contexts;

    public AdminPasswordController(AdminAccess access, SecurityContextRepository contexts) {
        this.access = access;
        this.contexts = contexts;
    }

    @GetMapping("/admin/confirm-password")
    public String form() {
        return "admin/confirm-password";
    }

    @PostMapping("/admin/confirm-password")
    public String confirm(@RequestParam String password, HttpServletRequest request,
                          HttpServletResponse response, Model model) {
        CurrentProfile principal = access.confirmPassword(password);
        if (principal == null) {
            model.addAttribute("passwordError", true);
            return "admin/confirm-password";
        }
        HttpSession session = request.getSession();
        String destination = (String) session.getAttribute(SecurityUtil.MODERATOR_RETURN_TO);
        session.removeAttribute(SecurityUtil.MODERATOR_RETURN_TO);
        request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities()));
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return "redirect:" + (destination == null ? "/admin/courses" : destination);
    }
}
