package com.hiresync.security;

import com.hiresync.model.entity.User;
import com.hiresync.model.enums.Role;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.io.IOException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Should continue filter chain without authenticating when Authorization header is missing")
    void doFilter_withoutAuthorizationHeader_continuesChain() throws ServletException, IOException {
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verify(jwtService, never()).validateToken(any());
    }

    @Test
    @DisplayName("Should continue filter chain without authenticating when header does not start with Bearer ")
    void doFilter_withNonBearerHeader_continuesChain() throws ServletException, IOException {
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verify(jwtService, never()).validateToken(any());
    }

    @Test
    @DisplayName("Should authenticate user and set SecurityContext when valid access token is provided")
    void doFilter_withValidAccessToken_authenticatesSuccessfully() throws ServletException, IOException {
        String token = "valid.access.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);

        User user = new User("recruiter@example.com", "hash", "Jane", "Doe", Role.RECRUITER);
        user.setId(UUID.randomUUID());
        UserDetails userDetails = CustomUserDetails.fromUser(user);

        when(jwtService.validateToken(token)).thenReturn(true);
        when(jwtService.extractTokenType(token)).thenReturn(JwtServiceImpl.TOKEN_TYPE_ACCESS);
        when(jwtService.extractEmail(token)).thenReturn("recruiter@example.com");
        when(userDetailsService.loadUserByUsername("recruiter@example.com")).thenReturn(userDetails);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo(userDetails);
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .extracting(Object::toString)
                .containsExactly("ROLE_RECRUITER");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Should not authenticate when token validation fails or token is revoked/blocklisted")
    void doFilter_withInvalidOrBlocklistedToken_doesNotAuthenticate() throws ServletException, IOException {
        String token = "invalid.or.revoked.jwt";
        request.addHeader("Authorization", "Bearer " + token);

        when(jwtService.validateToken(token)).thenReturn(false);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(userDetailsService, never()).loadUserByUsername(any());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Should reject and not authenticate when token is a REFRESH token instead of ACCESS token")
    void doFilter_withRefreshToken_rejectsAuthentication() throws ServletException, IOException {
        String token = "refresh.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);

        when(jwtService.validateToken(token)).thenReturn(true);
        when(jwtService.extractTokenType(token)).thenReturn(JwtServiceImpl.TOKEN_TYPE_REFRESH);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(userDetailsService, never()).loadUserByUsername(any());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Should handle UsernameNotFoundException gracefully and not authenticate")
    void doFilter_whenUserNotFound_continuesChainWithoutAuthentication() throws ServletException, IOException {
        String token = "valid.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);

        when(jwtService.validateToken(token)).thenReturn(true);
        when(jwtService.extractTokenType(token)).thenReturn(JwtServiceImpl.TOKEN_TYPE_ACCESS);
        when(jwtService.extractEmail(token)).thenReturn("deleted@example.com");
        when(userDetailsService.loadUserByUsername("deleted@example.com"))
                .thenThrow(new UsernameNotFoundException("User not found"));

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Should not re-authenticate if SecurityContext already holds an authentication")
    void doFilter_whenAlreadyAuthenticated_doesNotReauthenticate() throws ServletException, IOException {
        String token = "valid.jwt.token";
        request.addHeader("Authorization", "Bearer " + token);

        UsernamePasswordAuthenticationToken existingAuth =
                new UsernamePasswordAuthenticationToken("existingUser", null, null);
        SecurityContextHolder.getContext().setAuthentication(existingAuth);

        when(jwtService.validateToken(token)).thenReturn(true);
        when(jwtService.extractTokenType(token)).thenReturn(JwtServiceImpl.TOKEN_TYPE_ACCESS);
        when(jwtService.extractEmail(token)).thenReturn("newuser@example.com");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(existingAuth);
        verify(userDetailsService, never()).loadUserByUsername(any());
        verify(filterChain).doFilter(request, response);
    }
}
