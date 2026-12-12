package ir.riskstrategy.auth;

import ir.riskstrategy.auth.dto.AuthResponse;
import ir.riskstrategy.auth.dto.LoginRequest;
import ir.riskstrategy.auth.dto.UserProfileResponse;
import ir.riskstrategy.config.IranRiskProperties;
import ir.riskstrategy.security.AdminPrincipal;
import ir.riskstrategy.security.AuthCookieService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthCookieService cookieService;
    private final IranRiskProperties properties;

    public AuthController(AuthService authService, AuthCookieService cookieService, IranRiskProperties properties) {
        this.authService = authService;
        this.cookieService = cookieService;
        this.properties = properties;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        AuthService.IssuedSession session = authService.login(request.username().trim(), request.password());
        cookieService.write(response, session.rawRefreshToken(), properties.getSecurity().getRefresh().getTtl());
        return session.response();
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        AuthService.IssuedSession session = authService.refresh(cookieService.read(request));
        cookieService.write(response, session.rawRefreshToken(), properties.getSecurity().getRefresh().getTtl());
        return session.response();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(cookieService.read(request));
        cookieService.clear(response);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserProfileResponse me(@AuthenticationPrincipal AdminPrincipal principal) {
        return authService.currentUser(principal.getId());
    }
}
