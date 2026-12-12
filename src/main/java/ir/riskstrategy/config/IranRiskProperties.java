package ir.riskstrategy.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@ConfigurationProperties(prefix = "iranrisk")
public class IranRiskProperties {

    private final Security security = new Security();
    private final Admin admin = new Admin();
    private final Storage storage = new Storage();

    public Security getSecurity() {
        return security;
    }

    public Admin getAdmin() {
        return admin;
    }

    public Storage getStorage() {
        return storage;
    }

    @PostConstruct
    void validate() {
        if (security.jwt.secret == null || security.jwt.secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters");
        }
        if ("None".equalsIgnoreCase(security.cookie.sameSite) && !security.cookie.secure) {
            throw new IllegalStateException("COOKIE_SAME_SITE=None requires COOKIE_SECURE=true");
        }
        if (security.cors.originList().isEmpty()) {
            throw new IllegalStateException("PANEL_ALLOWED_ORIGINS must contain at least one origin");
        }
        if (storage.uploadDir == null || storage.uploadDir.isBlank()) {
            throw new IllegalStateException("UPLOAD_DIR must be set");
        }
        if (storage.resumeMaxBytes < 1 || storage.apkMaxBytes < 1) {
            throw new IllegalStateException("Upload size limits must be positive");
        }
    }

    public static class Security {
        private final Jwt jwt = new Jwt();
        private final Refresh refresh = new Refresh();
        private final Cookie cookie = new Cookie();
        private final Cors cors = new Cors();
        private String csrfHeader = "X-IranRisk-CSRF";
        private String csrfHeaderValue = "1";
        private boolean hstsEnabled = false;

        public Jwt getJwt() {
            return jwt;
        }

        public Refresh getRefresh() {
            return refresh;
        }

        public Cookie getCookie() {
            return cookie;
        }

        public Cors getCors() {
            return cors;
        }

        public String getCsrfHeader() {
            return csrfHeader;
        }

        public void setCsrfHeader(String csrfHeader) {
            this.csrfHeader = csrfHeader;
        }

        public String getCsrfHeaderValue() {
            return csrfHeaderValue;
        }

        public void setCsrfHeaderValue(String csrfHeaderValue) {
            this.csrfHeaderValue = csrfHeaderValue;
        }

        public boolean isHstsEnabled() {
            return hstsEnabled;
        }

        public void setHstsEnabled(boolean hstsEnabled) {
            this.hstsEnabled = hstsEnabled;
        }
    }

    public static class Jwt {
        private String secret = "";
        private String issuer = "https://api.riskstrategy.ir";
        private String audience = "iranrisk-admin";
        private Duration accessTokenTtl = Duration.ofMinutes(10);

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public String getAudience() {
            return audience;
        }

        public void setAudience(String audience) {
            this.audience = audience;
        }

        public Duration getAccessTokenTtl() {
            return accessTokenTtl;
        }

        public void setAccessTokenTtl(Duration accessTokenTtl) {
            this.accessTokenTtl = accessTokenTtl;
        }
    }

    public static class Refresh {
        private Duration ttl = Duration.ofDays(7);

        public Duration getTtl() {
            return ttl;
        }

        public void setTtl(Duration ttl) {
            this.ttl = ttl;
        }
    }

    public static class Cookie {
        private String name = "iranrisk_admin_refresh";
        private boolean secure = false;
        private String sameSite = "Lax";
        private String path = "/api/admin/v1/auth";

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public boolean isSecure() {
            return secure;
        }

        public void setSecure(boolean secure) {
            this.secure = secure;
        }

        public String getSameSite() {
            return sameSite;
        }

        public void setSameSite(String sameSite) {
            this.sameSite = sameSite;
        }

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }
    }

    public static class Cors {
        private String allowedOrigins = "http://localhost:5173";
        private String publicOrigins = "";

        public String getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(String allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }

        public String getPublicOrigins() {
            return publicOrigins;
        }

        public void setPublicOrigins(String publicOrigins) {
            this.publicOrigins = publicOrigins;
        }

        public List<String> originList() {
            return splitOrigins(allowedOrigins);
        }

        public List<String> publicOriginList() {
            return splitOrigins(publicOrigins);
        }

        private static List<String> splitOrigins(String origins) {
            return Arrays.stream(origins.split(","))
                    .map(String::trim)
                    .filter(origin -> !origin.isEmpty())
                    .toList();
        }
    }

    public static class Admin {
        private String initialUsername = "";
        private String initialPassword = "";

        public String getInitialUsername() {
            return initialUsername;
        }

        public void setInitialUsername(String initialUsername) {
            this.initialUsername = initialUsername;
        }

        public String getInitialPassword() {
            return initialPassword;
        }

        public void setInitialPassword(String initialPassword) {
            this.initialPassword = initialPassword;
        }
    }

    public static class Storage {
        private String uploadDir = "./uploads";
        private long resumeMaxBytes = 15L * 1024 * 1024;
        private long apkMaxBytes = 250L * 1024 * 1024;

        public String getUploadDir() {
            return uploadDir;
        }

        public void setUploadDir(String uploadDir) {
            this.uploadDir = uploadDir;
        }

        public long getResumeMaxBytes() {
            return resumeMaxBytes;
        }

        public void setResumeMaxBytes(long resumeMaxBytes) {
            this.resumeMaxBytes = resumeMaxBytes;
        }

        public long getApkMaxBytes() {
            return apkMaxBytes;
        }

        public void setApkMaxBytes(long apkMaxBytes) {
            this.apkMaxBytes = apkMaxBytes;
        }
    }
}
