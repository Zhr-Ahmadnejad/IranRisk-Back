package ir.riskstrategy.auth;

import ir.riskstrategy.role.Role;
import ir.riskstrategy.role.RoleRepository;
import ir.riskstrategy.user.AdminUser;
import ir.riskstrategy.user.AdminUserRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthIntegrationTest {

    private static final String ORIGIN = "http://localhost:5173";
    private static final String CSRF = "X-IranRisk-CSRF";
    private static final String COOKIE = "iranrisk_admin_refresh";
    private static final String PASSWORD = "correct-password";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("iranrisk.security.jwt.secret", () -> "test-jwt-secret-that-is-at-least-32-characters");
        registry.add("iranrisk.admin.initial-username", () -> "");
        registry.add("iranrisk.admin.initial-password", () -> "");
        registry.add("iranrisk.security.cookie.secure", () -> "false");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminUserRepository users;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void cleanDatabase() {
        refreshTokens.deleteAll();
        users.deleteAll();
        roles.deleteAll();
    }

    @Test
    void loginReturnsBearerTokenProfileAndHttpOnlyCookie() throws Exception {
        createUser("admin", Role.SUPER_ADMIN);

        MvcResult result = mockMvc.perform(post("/api/admin/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(600))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.username").value("admin"))
                .andExpect(jsonPath("$.user.roles[0]").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(cookie().httpOnly(COOKIE, true))
                .andExpect(cookie().exists(COOKIE))
                .andReturn();

        String setCookie = result.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).doesNotContain("Domain=");
        assertThat(setCookie).contains("Path=/api/admin/v1/auth");
    }

    @Test
    void invalidCredentialsUseTheSameResponseForUnknownUserAndWrongPassword() throws Exception {
        createUser("admin", Role.SUPER_ADMIN);

        mockMvc.perform(post("/api/admin/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        mockMvc.perform(post("/api/admin/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"missing\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Invalid username or password."));
    }

    @Test
    void refreshRotatesTheCookieAndReuseRevokesTheFamily() throws Exception {
        createUser("admin", Role.SUPER_ADMIN);
        String first = loginCookie("admin");
        String second = refreshCookie(first);

        assertThat(second).isNotEqualTo(first);

        mockMvc.perform(refresh(first))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_REUSE"));

        mockMvc.perform(refresh(second))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_REUSE"));
    }

    @Test
    void logoutRevokesTheSessionAndClearsTheCookie() throws Exception {
        createUser("admin", Role.SUPER_ADMIN);
        String token = loginCookie("admin");

        MvcResult logout = mockMvc.perform(post("/api/admin/v1/auth/logout")
                        .cookie(new Cookie(COOKIE, token))
                        .header("Origin", ORIGIN)
                        .header(CSRF, "1"))
                .andExpect(status().isNoContent())
                .andReturn();

        assertThat(logout.getResponse().getHeader("Set-Cookie")).contains("Max-Age=0");

        mockMvc.perform(refresh(token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/admin/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void roleOtherThanSuperAdminIsForbidden() throws Exception {
        createUser("editor", "EDITOR");
        String accessToken = loginAccessToken("editor");

        mockMvc.perform(get("/api/admin/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void corsAllowsOnlyTheConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/admin/v1/auth/login")
                        .header("Origin", ORIGIN)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ORIGIN))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        mockMvc.perform(get("/api/admin/v1/auth/me").header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void validationErrorsReturnFieldDetails() throws Exception {
        mockMvc.perform(post("/api/admin/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2))
                .andExpect(jsonPath("$.path").value("/api/admin/v1/auth/login"));
    }

    @Test
    void refreshWithoutTheCsrfHeaderIsRejected() throws Exception {
        createUser("admin", Role.SUPER_ADMIN);
        String token = loginCookie("admin");

        mockMvc.perform(post("/api/admin/v1/auth/refresh")
                        .cookie(new Cookie(COOKIE, token))
                        .header("Origin", ORIGIN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_REJECTED"));
    }

    private void createUser(String username, String roleName) {
        Role role = roles.findByName(roleName).orElseGet(() -> roles.save(new Role(roleName)));
        AdminUser user = new AdminUser(username, passwordEncoder.encode(PASSWORD));
        user.addRole(role);
        users.save(user);
    }

    private String loginCookie(String username) throws Exception {
        MvcResult result = login(username);
        Cookie cookie = result.getResponse().getCookie(COOKIE);
        assertThat(cookie).isNotNull();
        return cookie.getValue();
    }

    private String loginAccessToken(String username) throws Exception {
        return com.jayway.jsonpath.JsonPath.read(login(username).getResponse().getContentAsString(), "$.accessToken");
    }

    private MvcResult login(String username) throws Exception {
        return mockMvc.perform(post("/api/admin/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
    }

    private String refreshCookie(String current) throws Exception {
        MvcResult result = mockMvc.perform(refresh(current))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        Cookie cookie = result.getResponse().getCookie(COOKIE);
        assertThat(cookie).isNotNull();
        return cookie.getValue();
    }

    private org.springframework.test.web.servlet.RequestBuilder refresh(String token) {
        return post("/api/admin/v1/auth/refresh")
                .cookie(new Cookie(COOKIE, token))
                .header("Origin", ORIGIN)
                .header(CSRF, "1");
    }
}
