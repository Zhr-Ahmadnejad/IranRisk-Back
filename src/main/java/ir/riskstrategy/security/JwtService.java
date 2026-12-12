package ir.riskstrategy.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import ir.riskstrategy.config.IranRiskProperties;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private final IranRiskProperties properties;
    private final Clock clock;
    private final SecretKey key;

    public JwtService(IranRiskProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        this.key = Keys.hmacShaKeyFor(properties.getSecurity().getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(AdminPrincipal principal) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(properties.getSecurity().getJwt().getAccessTokenTtl());
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(principal.getId().toString())
                .claim("username", principal.getUsername())
                .claim("roles", principal.getRoles())
                .issuer(properties.getSecurity().getJwt().getIssuer())
                .audience().add(properties.getSecurity().getJwt().getAudience()).and()
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }

    public AdminPrincipal parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(properties.getSecurity().getJwt().getIssuer())
                    .requireAudience(properties.getSecurity().getJwt().getAudience())
                    .clockSkewSeconds(0)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String username = claims.get("username", String.class);
            Object rolesClaim = claims.get("roles");
            if (username == null || !(rolesClaim instanceof List<?> rawRoles)) {
                throw new JwtException("Access token is missing required claims");
            }
            List<String> roles = rawRoles.stream().map(String::valueOf).toList();
            return new AdminPrincipal(UUID.fromString(claims.getSubject()), username, roles);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new JwtException("Access token is invalid");
        }
    }

    public long accessTokenSeconds() {
        return properties.getSecurity().getJwt().getAccessTokenTtl().toSeconds();
    }
}
