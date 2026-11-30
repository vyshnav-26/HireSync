package com.hiresync.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hiresync.controller.HealthCheckController;
import com.hiresync.model.dto.ApiResponse;
import com.hiresync.model.entity.User;
import com.hiresync.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {HealthCheckController.class, SecurityFilterChainIntegrationTest.TestSecurityController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        SecurityFilterChainIntegrationTest.TestSecurityController.class
})
class SecurityFilterChainIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private static final String CANDIDATE_TOKEN = "candidate.token";
    private static final String RECRUITER_TOKEN = "recruiter.token";
    private static final String ADMIN_TOKEN = "admin.token";

    @RestController
    static class TestSecurityController {

        @GetMapping("/api/v1/public/info")
        public ApiResponse<String> publicInfo() {
            return ApiResponse.success("Public data");
        }

        @PostMapping("/api/v1/jobs")
        public ApiResponse<String> createJob() {
            return ApiResponse.success("Job created");
        }

        @GetMapping("/api/v1/applications")
        public ApiResponse<String> listApplications() {
            return ApiResponse.success("Applications list");
        }

        @PostMapping("/api/v1/applications/123/review")
        public ApiResponse<String> reviewApplication() {
            return ApiResponse.success("Review recorded");
        }

        @GetMapping("/api/v1/admin/dashboard")
        public ApiResponse<String> adminDashboard() {
            return ApiResponse.success("Admin dashboard");
        }
    }

    @BeforeEach
    void setUp() {
        // Setup candidate user
        User candidate = new User("cand@hiresync.com", "hash", "John", "Doe", Role.CANDIDATE);
        candidate.setId(UUID.randomUUID());
        CustomUserDetails candidateDetails = CustomUserDetails.fromUser(candidate);

        when(jwtService.validateToken(CANDIDATE_TOKEN)).thenReturn(true);
        when(jwtService.extractTokenType(CANDIDATE_TOKEN)).thenReturn(JwtServiceImpl.TOKEN_TYPE_ACCESS);
        when(jwtService.extractEmail(CANDIDATE_TOKEN)).thenReturn("cand@hiresync.com");
        when(userDetailsService.loadUserByUsername("cand@hiresync.com")).thenReturn(candidateDetails);

        // Setup recruiter user
        User recruiter = new User("rec@hiresync.com", "hash", "Jane", "Recruiter", Role.RECRUITER);
        recruiter.setId(UUID.randomUUID());
        CustomUserDetails recruiterDetails = CustomUserDetails.fromUser(recruiter);

        when(jwtService.validateToken(RECRUITER_TOKEN)).thenReturn(true);
        when(jwtService.extractTokenType(RECRUITER_TOKEN)).thenReturn(JwtServiceImpl.TOKEN_TYPE_ACCESS);
        when(jwtService.extractEmail(RECRUITER_TOKEN)).thenReturn("rec@hiresync.com");
        when(userDetailsService.loadUserByUsername("rec@hiresync.com")).thenReturn(recruiterDetails);

        // Setup admin user
        User admin = new User("admin@hiresync.com", "hash", "Boss", "Admin", Role.ADMIN);
        admin.setId(UUID.randomUUID());
        CustomUserDetails adminDetails = CustomUserDetails.fromUser(admin);

        when(jwtService.validateToken(ADMIN_TOKEN)).thenReturn(true);
        when(jwtService.extractTokenType(ADMIN_TOKEN)).thenReturn(JwtServiceImpl.TOKEN_TYPE_ACCESS);
        when(jwtService.extractEmail(ADMIN_TOKEN)).thenReturn("admin@hiresync.com");
        when(userDetailsService.loadUserByUsername("admin@hiresync.com")).thenReturn(adminDetails);
    }

    @Test
    @DisplayName("Public routes (/api/v1/health, /api/v1/public/**) are accessible without token")
    void publicRoutes_accessibleWithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status", is("UP")));

        mockMvc.perform(get("/api/v1/public/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", is("Public data")));
    }

    @Test
    @DisplayName("Protected endpoint without token returns 401 Unauthorized with standard ApiResponse")
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/jobs"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Unauthorized")))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("Candidate accessing recruiter-only route receives 403 Forbidden with standard ApiResponse")
    void recruiterEndpoint_accessedByCandidate_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/jobs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + CANDIDATE_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Forbidden")))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("Candidate accessing application review route receives 403 Forbidden")
    void reviewEndpoint_accessedByCandidate_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/applications/123/review")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + CANDIDATE_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("Recruiter accessing recruiter job endpoint succeeds with 200")
    void recruiterEndpoint_accessedByRecruiter_returns200() throws Exception {
        mockMvc.perform(post("/api/v1/jobs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + RECRUITER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", is("Job created")));
    }

    @Test
    @DisplayName("Admin accessing recruiter job endpoint succeeds with 200")
    void recruiterEndpoint_accessedByAdmin_returns200() throws Exception {
        mockMvc.perform(post("/api/v1/jobs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));
    }

    @Test
    @DisplayName("Candidate accessing applications endpoint succeeds with 200")
    void candidateEndpoint_accessedByCandidate_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/applications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + CANDIDATE_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", is("Applications list")));
    }

    @Test
    @DisplayName("Recruiter accessing admin dashboard receives 403 Forbidden")
    void adminEndpoint_accessedByRecruiter_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + RECRUITER_TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("Admin accessing admin dashboard succeeds with 200")
    void adminEndpoint_accessedByAdmin_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ADMIN_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", is("Admin dashboard")));
    }

    @Test
    @DisplayName("CORS preflight OPTIONS request returns 200 with allowed origin headers")
    void corsPreflight_optionsRequest_succeeds() throws Exception {
        mockMvc.perform(options("/api/v1/jobs")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().exists("Access-Control-Allow-Methods"));
    }
}
