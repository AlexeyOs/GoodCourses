package net.os.goodcourses.configuration;

import java.security.SecureRandom;
import java.util.Base64;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.os.goodcourses.model.CurrentProfile;
import net.os.goodcourses.service.SessionCredentials;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.rememberme.AbstractRememberMeServices;
import org.springframework.security.web.authentication.rememberme.InvalidCookieException;

final class VersionedRememberMeServices extends AbstractRememberMeServices {
    private final SecureRandom random = new SecureRandom();
    private final SessionCredentials credentials;

    VersionedRememberMeServices(String key, UserDetailsService users, SessionCredentials credentials) {
        super(key, users);
        this.credentials = credentials;
    }

    @Override
    protected void onLoginSuccess(HttpServletRequest request, HttpServletResponse response, Authentication auth) {
        String series = randomValue();
        String token = randomValue();
        if (auth.getPrincipal() instanceof CurrentProfile profile && credentials.issue(profile, series, token)) {
            setCookie(new String[]{series, token}, getTokenValiditySeconds(), request, response);
        } else {
            cancelCookie(request, response);
        }
    }

    @Override
    protected UserDetails processAutoLoginCookie(String[] values, HttpServletRequest request,
                                                 HttpServletResponse response) {
        if (values.length != 2) {
            throw new InvalidCookieException("Некорректный формат постоянного входа");
        }
        String token = randomValue();
        CurrentProfile profile = credentials.rotate(values[0], values[1], token, getTokenValiditySeconds());
        setCookie(new String[]{values[0], token}, getTokenValiditySeconds(), request, response);
        return profile;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication auth) {
        super.logout(request, response, auth);
        if (auth != null && auth.getPrincipal() instanceof CurrentProfile profile) {
            credentials.forget(profile);
        }
    }

    private String randomValue() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
