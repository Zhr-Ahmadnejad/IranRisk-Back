package ir.riskstrategy.security;

import ir.riskstrategy.config.IranRiskProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class AuthCookieService {

    private final IranRiskProperties properties;

    public AuthCookieService(IranRiskProperties properties) {
        this.properties = properties;
    }

    public void write(HttpServletResponse response, String rawToken, Duration maxAge) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(rawToken, maxAge).toString());
    }

    public void clear(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString());
    }

    public String read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String name = properties.getSecurity().getCookie().getName();
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        IranRiskProperties.Cookie settings = properties.getSecurity().getCookie();
        return ResponseCookie.from(settings.getName(), value)
                .httpOnly(true)
                .secure(settings.isSecure())
                .sameSite(settings.getSameSite())
                .path(settings.getPath())
                .maxAge(maxAge)
                .build();
    }
}
