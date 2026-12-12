package ir.riskstrategy.auth;

import ir.riskstrategy.auth.dto.AuthResponse;
import ir.riskstrategy.auth.dto.UserProfileResponse;
import ir.riskstrategy.common.error.ApiException;
import ir.riskstrategy.common.error.ErrorCode;
import ir.riskstrategy.config.IranRiskProperties;
import ir.riskstrategy.role.Role;
import ir.riskstrategy.security.AdminPrincipal;
import ir.riskstrategy.security.JwtService;
import ir.riskstrategy.user.AdminUser;
import ir.riskstrategy.user.AdminUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final AdminUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenHasher hasher;
    private final IranRiskProperties properties;
    private final Clock clock;
    private final TransactionTemplate transactions;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String dummyPasswordHash;

    public AuthService(
            AdminUserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenHasher hasher,
            IranRiskProperties properties,
            Clock clock,
            PlatformTransactionManager transactionManager
    ) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.hasher = hasher;
        this.properties = properties;
        this.clock = clock;
        this.transactions = new TransactionTemplate(transactionManager);
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public IssuedSession login(String username, String password) {
        AdminUser user = users.findByUsername(username).orElse(null);
        String hash = user == null ? dummyPasswordHash : user.getPasswordHash();
        boolean matches = passwordEncoder.matches(password, hash);
        if (user == null || !user.isEnabled() || !matches) {
            throw invalidCredentials();
        }
        return issue(user, UUID.randomUUID());
    }

    public IssuedSession refresh(String rawToken) {
        // Revocation must commit before the error response. A runtime exception inside
        // the transaction would roll the family revocation back and leave the rotated token usable.
        RefreshDecision decision = transactions.execute(status -> decideRefresh(rawToken));
        if (decision == null || decision.isInvalid()) {
            throw refreshRejected();
        }
        if (decision.isReuse()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.REFRESH_REUSE, "Refresh token reuse was detected.");
        }
        return decision.session();
    }

    private RefreshDecision decideRefresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return RefreshDecision.invalid();
        }
        RefreshToken current = refreshTokens.findByTokenHashForUpdate(hasher.hash(rawToken)).orElse(null);
        if (current == null) {
            return RefreshDecision.invalid();
        }
        if (current.isRevoked()) {
            refreshTokens.revokeFamily(current.getFamilyId());
            return RefreshDecision.reuseDetected();
        }
        if (current.getExpiresAt().isBefore(Instant.now(clock))) {
            current.setRevoked(true);
            return RefreshDecision.invalid();
        }
        AdminUser user = users.findWithRolesById(current.getUser().getId()).filter(AdminUser::isEnabled).orElse(null);
        if (user == null) {
            return RefreshDecision.invalid();
        }
        IssuedSession issued = issue(user, current.getFamilyId());
        current.setRevoked(true);
        current.setReplacedBy(issued.refreshTokenId());
        return RefreshDecision.issued(issued);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokens.findByTokenHashForUpdate(hasher.hash(rawToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId()));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse currentUser(UUID userId) {
        AdminUser user = users.findWithRolesById(userId).filter(AdminUser::isEnabled).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "Authentication is required."));
        return profile(user);
    }

    private IssuedSession issue(AdminUser user, UUID familyId) {
        String rawRefreshToken = newRefreshToken();
        Instant expiresAt = Instant.now(clock).plus(properties.getSecurity().getRefresh().getTtl());
        RefreshToken refreshToken = new RefreshToken(user, hasher.hash(rawRefreshToken), familyId, expiresAt);
        refreshTokens.save(refreshToken);
        AdminPrincipal principal = new AdminPrincipal(user.getId(), user.getUsername(), roleNames(user));
        AuthResponse response = new AuthResponse(
                jwtService.createAccessToken(principal),
                "Bearer",
                jwtService.accessTokenSeconds(),
                profile(user)
        );
        return new IssuedSession(response, rawRefreshToken, refreshToken.getId());
    }

    private UserProfileResponse profile(AdminUser user) {
        return new UserProfileResponse(user.getId(), user.getUsername(), roleNames(user));
    }

    private List<String> roleNames(AdminUser user) {
        return user.getRoles().stream().map(Role::getName).sorted().toList();
    }

    private String newRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid username or password.");
    }

    private ApiException refreshRejected() {
        return new ApiException(HttpStatus.UNAUTHORIZED, ErrorCode.REFRESH_REJECTED, "Refresh token is invalid.");
    }

    public record IssuedSession(AuthResponse response, String rawRefreshToken, UUID refreshTokenId) {
    }

    private static final class RefreshDecision {
        private final IssuedSession issuedSession;
        private final boolean reuse;
        private final boolean rejected;

        private RefreshDecision(IssuedSession issuedSession, boolean reuse, boolean rejected) {
            this.issuedSession = issuedSession;
            this.reuse = reuse;
            this.rejected = rejected;
        }

        private static RefreshDecision issued(IssuedSession session) {
            return new RefreshDecision(session, false, false);
        }

        private static RefreshDecision reuseDetected() {
            return new RefreshDecision(null, true, false);
        }

        private static RefreshDecision invalid() {
            return new RefreshDecision(null, false, true);
        }

        private IssuedSession session() {
            return issuedSession;
        }

        private boolean isReuse() {
            return reuse;
        }

        private boolean isInvalid() {
            return rejected;
        }
    }
}
