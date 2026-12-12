package ir.riskstrategy.cms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import ir.riskstrategy.appdistribution.AndroidReleaseRepository;
import ir.riskstrategy.auth.RefreshTokenRepository;
import ir.riskstrategy.resume.ResumeFileRepository;
import ir.riskstrategy.role.Role;
import ir.riskstrategy.role.RoleRepository;
import ir.riskstrategy.user.AdminUser;
import ir.riskstrategy.user.AdminUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ContentManagementTest {

    private static final String PASSWORD = "correct-password";
    private static final byte[] PDF = "%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
    private static final Path STORAGE = createStorage();

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("iranrisk.security.jwt.secret", () -> "test-jwt-secret-that-is-at-least-32-characters");
        registry.add("iranrisk.admin.initial-username", () -> "");
        registry.add("iranrisk.admin.initial-password", () -> "");
        registry.add("iranrisk.storage.upload-dir", () -> STORAGE.toString());
        registry.add("iranrisk.storage.resume-max-bytes", () -> "256");
        registry.add("iranrisk.storage.apk-max-bytes", () -> "4096");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AboutPageRepository pages;

    @Autowired
    private ResumeFileRepository resumes;

    @Autowired
    private AndroidReleaseRepository releases;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @Autowired
    private AdminUserRepository users;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mappings;

    @BeforeEach
    void reset() throws Exception {
        releases.deleteAll();
        resumes.deleteAll();
        refreshTokens.deleteAll();
        users.deleteAll();
        roles.deleteAll();
        String seed = Files.readString(Path.of("src/main/resources/db/migration/about-seed.json"));
        AboutPage page = pages.findById((short) 1).orElseThrow();
        page.setDraftContent(seed);
        page.setPublishedContent(seed);
        pages.save(page);
        clearCategory("resume");
        clearCategory("android-apk");
    }

    @Test
    void draftStaysPrivateUntilPublish() throws Exception {
        mockMvc.perform(get("/api/public/v1/pages/about"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.banner.title").value("درباره ما"))
                .andExpect(jsonPath("$.resume.downloadButtonLabel").value("دانلود رزومه"))
                .andExpect(jsonPath("$.services.length()").value(6))
                .andExpect(jsonPath("$.draft").doesNotExist())
                .andExpect(jsonPath("$.hasUnpublishedChanges").doesNotExist());

        JsonNode admin = objectMapper.readTree(mockMvc.perform(get("/api/admin/v1/pages/about")
                        .header("Authorization", bearer("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasUnpublishedChanges").value(false))
                .andReturn().getResponse().getContentAsString());
        ((ObjectNode) admin.get("draft").get("banner")).put("title", "عنوان پیش‌نویس");

        mockMvc.perform(put("/api/admin/v1/pages/about")
                        .header("Authorization", bearer("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(admin.get("draft"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasUnpublishedChanges").value(true))
                .andExpect(jsonPath("$.draft.banner.title").value("عنوان پیش‌نویس"))
                .andExpect(jsonPath("$.published.banner.title").value("درباره ما"));

        mockMvc.perform(get("/api/public/v1/pages/about"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.banner.title").value("درباره ما"));

        mockMvc.perform(post("/api/admin/v1/pages/about/publish")
                        .header("Authorization", bearer("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasUnpublishedChanges").value(false));

        mockMvc.perform(get("/api/public/v1/pages/about"))
                .andExpect(jsonPath("$.banner.title").value("عنوان پیش‌نویس"));
    }

    @Test
    void aboutValidationRejectsAnEmptyDocument() throws Exception {
        mockMvc.perform(put("/api/admin/v1/pages/about")
                        .header("Authorization", bearer("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors").isNotEmpty());
    }

    @Test
    void resumeUploadDownloadAndDelete() throws Exception {
        mockMvc.perform(get("/api/public/v1/pages/about/resume/metadata"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
        mockMvc.perform(get("/api/public/v1/pages/about/resume"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        MvcResult uploaded = uploadResume("resume.pdf", "application/pdf", PDF);
        uploaded.getResponse().setCharacterEncoding(StandardCharsets.UTF_8.name());
        String body = uploaded.getResponse().getContentAsString();
        assertThat(body).doesNotContain(STORAGE.toString()).doesNotContain("storageName");
        String storageName = resumes.findById((short) 1).orElseThrow().getStorageName();
        assertThat(body).doesNotContain(storageName);

        mockMvc.perform(get("/api/public/v1/pages/about/resume"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("resume.pdf")))
                .andExpect(content().bytes(PDF));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/v1/pages/about/resume")
                        .file(new MockMultipartFile("file", "notes.txt", "application/pdf", PDF))
                        .header("Authorization", bearer("admin")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_REJECTED"));
        mockMvc.perform(get("/api/public/v1/pages/about/resume")).andExpect(content().bytes(PDF));

        byte[] oversized = new byte[300];
        System.arraycopy(PDF, 0, oversized, 0, PDF.length);
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/v1/pages/about/resume")
                        .file(new MockMultipartFile("file", "big.pdf", "application/pdf", oversized))
                        .header("Authorization", bearer("admin")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_REJECTED"));
        mockMvc.perform(get("/api/public/v1/pages/about/resume")).andExpect(content().bytes(PDF));

        mockMvc.perform(delete("/api/admin/v1/pages/about/resume").header("Authorization", bearer("admin")))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/public/v1/pages/about/resume/metadata"))
                .andExpect(jsonPath("$.available").value(false));
        mockMvc.perform(get("/api/public/v1/pages/about/resume"))
                .andExpect(status().isNotFound());
        assertThat(Files.list(STORAGE.resolve("resume")).filter(path -> path.getFileName().toString().endsWith(".pdf")).count()).isZero();
    }

    @Test
    void apkIsPublicOnlyWhenPublishedAndFailedReplacementKeepsThePreviousFile() throws Exception {
        mockMvc.perform(get("/api/public/v1/app-distribution/android"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.versionName").doesNotExist());
        mockMvc.perform(get("/api/public/v1/app-distribution/android/download"))
                .andExpect(status().isNotFound());

        byte[] first = apk("AndroidManifest.xml");
        uploadApk("iran-risk.apk", first, "1.0.0", 1, "یادداشت انتشار", "8.0", false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(false))
                .andExpect(jsonPath("$.storageName").doesNotExist())
                .andExpect(jsonPath("$.originalFileName").value("iran-risk.apk"));
        mockMvc.perform(get("/api/public/v1/app-distribution/android"))
                .andExpect(jsonPath("$.available").value(false));
        mockMvc.perform(get("/api/public/v1/app-distribution/android/download"))
                .andExpect(status().isNotFound());

        MvcResult published = uploadApk("iran-risk.apk", first, "1.2.0", 12, "یادداشت انتشار", "8.0", true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.versionName").value("1.2.0"))
                .andExpect(jsonPath("$.versionCode").value(12))
                .andExpect(jsonPath("$.sha256").exists())
                .andReturn();
        String adminBody = published.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(adminBody).doesNotContain(STORAGE.toString());
        String storageName = releases.findByCurrentReleaseTrue().orElseThrow().getStorageName();
        assertThat(adminBody).doesNotContain(storageName);

        mockMvc.perform(get("/api/public/v1/app-distribution/android"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.versionName").value("1.2.0"))
                .andExpect(jsonPath("$.releaseNotes").value("یادداشت انتشار"))
                .andExpect(jsonPath("$.originalFileName").doesNotExist())
                .andExpect(jsonPath("$.storageName").doesNotExist());
        mockMvc.perform(get("/api/public/v1/app-distribution/android/download"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/vnd.android.package-archive"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(first));

        uploadApk("fake.apk", "not-an-apk".getBytes(StandardCharsets.US_ASCII), "9.9.9", 99, null, null, true)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_REJECTED"));
        uploadApk("plain.zip", apk("readme.txt"), "9.9.9", 99, null, null, true)
                .andExpect(status().isBadRequest());
        uploadApk("app.txt", first, "9.9.9", 99, null, null, true)
                .andExpect(status().isBadRequest());
        byte[] oversized = new byte[5000];
        System.arraycopy(first, 0, oversized, 0, first.length);
        uploadApk("big.apk", oversized, "9.9.9", 99, null, null, true)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_REJECTED"));

        mockMvc.perform(get("/api/public/v1/app-distribution/android/download"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(first));
        assertThat(Files.list(STORAGE.resolve("android-apk")).filter(path -> path.getFileName().toString().endsWith(".part")).count()).isZero();

        mockMvc.perform(delete("/api/admin/v1/app-distribution/android").header("Authorization", bearer("admin")))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/public/v1/app-distribution/android"))
                .andExpect(jsonPath("$.available").value(false));
    }

    @ParameterizedTest
    @MethodSource("adminEndpoints")
    void adminEndpointsRejectAnonymousUsers(RequestBuilder request) throws Exception {
        mockMvc.perform(request).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @ParameterizedTest
    @MethodSource("adminEndpoints")
    void adminEndpointsRejectOtherRoles(RequestBuilder request) throws Exception {
        refreshTokens.deleteAll();
        users.deleteAll();
        createUser("editor", "EDITOR");
        mockMvc.perform(withToken(request, accessToken("editor")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void routesDoNotConflict() {
        var routes = mappings.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPatternValues().stream()
                        .flatMap(pattern -> info.getMethodsCondition().getMethods().stream()
                                .map(method -> method.name() + " " + pattern)))
                .toList();
        assertThat(routes).doesNotHaveDuplicates();
        assertThat(routes).contains(
                "GET /api/admin/v1/pages/about",
                "PUT /api/admin/v1/pages/about",
                "POST /api/admin/v1/pages/about/publish",
                "PUT /api/admin/v1/pages/about/resume",
                "DELETE /api/admin/v1/pages/about/resume",
                "GET /api/public/v1/pages/about",
                "GET /api/public/v1/pages/about/resume",
                "GET /api/public/v1/pages/about/resume/metadata",
                "GET /api/admin/v1/app-distribution/android",
                "PUT /api/admin/v1/app-distribution/android",
                "DELETE /api/admin/v1/app-distribution/android",
                "GET /api/public/v1/app-distribution/android",
                "GET /api/public/v1/app-distribution/android/download"
        );
    }

    private static Stream<RequestBuilder> adminEndpoints() {
        return Stream.of(
                get("/api/admin/v1/pages/about"),
                put("/api/admin/v1/pages/about").contentType(MediaType.APPLICATION_JSON).content("{}"),
                post("/api/admin/v1/pages/about/publish"),
                multipart(HttpMethod.PUT, "/api/admin/v1/pages/about/resume")
                        .file(new MockMultipartFile("file", "resume.pdf", "application/pdf", PDF)),
                delete("/api/admin/v1/pages/about/resume"),
                get("/api/admin/v1/app-distribution/android"),
                multipart(HttpMethod.PUT, "/api/admin/v1/app-distribution/android")
                        .file(new MockMultipartFile("file", "app.apk", "application/octet-stream", new byte[] {1}))
                        .param("versionName", "1.0.0")
                        .param("versionCode", "1")
                        .param("published", "false"),
                delete("/api/admin/v1/app-distribution/android")
        );
    }

    private MvcResult uploadResume(String filename, String contentType, byte[] bytes) throws Exception {
        return mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/v1/pages/about/resume")
                        .file(new MockMultipartFile("file", filename, contentType, bytes))
                        .header("Authorization", bearer("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.fileName").value(filename))
                .andReturn();
    }

    private org.springframework.test.web.servlet.ResultActions uploadApk(
            String filename,
            byte[] bytes,
            String versionName,
            int versionCode,
            String releaseNotes,
            String minimumAndroidVersion,
            boolean published
    ) throws Exception {
        var request = multipart(HttpMethod.PUT, "/api/admin/v1/app-distribution/android")
                .file(new MockMultipartFile("file", filename, "application/octet-stream", bytes))
                .param("versionName", versionName)
                .param("versionCode", Integer.toString(versionCode))
                .param("published", Boolean.toString(published))
                .header("Authorization", bearer("admin"));
        if (releaseNotes != null) {
            request.param("releaseNotes", releaseNotes);
        }
        if (minimumAndroidVersion != null) {
            request.param("minimumAndroidVersion", minimumAndroidVersion);
        }
        return mockMvc.perform(request);
    }

    private String bearer(String username) throws Exception {
        createUser(username, Role.SUPER_ADMIN);
        return "Bearer " + accessToken(username);
    }

    private String accessToken(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private void createUser(String username, String roleName) {
        if (users.existsByUsername(username)) {
            return;
        }
        Role role = roles.findByName(roleName).orElseGet(() -> roles.save(new Role(roleName)));
        AdminUser user = new AdminUser(username, passwordEncoder.encode(PASSWORD));
        user.addRole(role);
        users.save(user);
    }

    private RequestBuilder withToken(RequestBuilder request, String token) {
        return servletRequest -> {
            var built = request.buildRequest(servletRequest);
            built.addHeader("Authorization", "Bearer " + token);
            return built;
        };
    }

    @Test
    void publicGetAllowsThePublicOriginWithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/public/v1/pages/about").header("Origin", "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"))
                .andExpect(header().string("Cache-Control", "no-cache"));

        mockMvc.perform(get("/api/public/v1/pages/about").header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    private static byte[] apk(String entryName) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            zip.putNextEntry(new ZipEntry(entryName));
            zip.write("<manifest/>".getBytes(StandardCharsets.US_ASCII));
            zip.closeEntry();
        }
        return output.toByteArray();
    }

    private static void clearCategory(String category) throws Exception {
        Path directory = STORAGE.resolve(category);
        if (!Files.exists(directory)) {
            return;
        }
        try (var paths = Files.list(directory)) {
            for (Path path : paths.toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static Path createStorage() {
        try {
            Path path = Files.createTempDirectory("iranrisk-cms");
            Files.createDirectories(path.resolve("tmp"));
            return path;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
