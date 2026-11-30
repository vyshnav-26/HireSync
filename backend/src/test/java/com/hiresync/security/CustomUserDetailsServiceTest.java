package com.hiresync.security;

import com.hiresync.model.entity.User;
import com.hiresync.model.enums.Role;
import com.hiresync.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User(
                UUID.randomUUID(),
                "test@example.com",
                "$2a$10$hashedPasswordValue",
                "Alice",
                "Smith",
                Role.RECRUITER,
                null,
                null
        );
    }

    @Test
    @DisplayName("Should return CustomUserDetails when user exists by email")
    void loadUserByUsername_whenUserExists_returnsCustomUserDetails() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(sampleUser));

        UserDetails userDetails = userDetailsService.loadUserByUsername("test@example.com");

        assertThat(userDetails).isNotNull();
        assertThat(userDetails.getUsername()).isEqualTo("test@example.com");
        assertThat(userDetails.getPassword()).isEqualTo("$2a$10$hashedPasswordValue");
        assertThat(userDetails.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_RECRUITER");
        assertThat(userDetails.isAccountNonExpired()).isTrue();
        assertThat(userDetails.isAccountNonLocked()).isTrue();
        assertThat(userDetails.isCredentialsNonExpired()).isTrue();
        assertThat(userDetails.isEnabled()).isTrue();

        verify(userRepository).findByEmail("test@example.com");
    }

    @Test
    @DisplayName("Should normalize email to lower case and trim whitespace")
    void loadUserByUsername_normalizesEmail() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(sampleUser));

        UserDetails userDetails = userDetailsService.loadUserByUsername("  TEST@example.com  ");

        assertThat(userDetails).isNotNull();
        assertThat(userDetails.getUsername()).isEqualTo("test@example.com");
        verify(userRepository).findByEmail("test@example.com");
    }

    @Test
    @DisplayName("Should throw UsernameNotFoundException when user does not exist")
    void loadUserByUsername_whenUserNotFound_throwsException() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("unknown@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("User not found with email: unknown@example.com");

        verify(userRepository).findByEmail("unknown@example.com");
    }

    @Test
    @DisplayName("Should throw UsernameNotFoundException when email is null or empty")
    void loadUserByUsername_whenEmailBlank_throwsException() {
        assertThatThrownBy(() -> userDetailsService.loadUserByUsername(null))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("Email cannot be empty");

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("   "))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("Email cannot be empty");
    }

    @Test
    @DisplayName("Should properly map CANDIDATE and ADMIN roles with ROLE_ prefix")
    void loadUserByUsername_mapsOtherRolesCorrectly() {
        User adminUser = new User(
                UUID.randomUUID(),
                "admin@example.com",
                "$2a$10$hashedPassword",
                "Admin",
                "User",
                Role.ADMIN,
                null,
                null
        );
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(adminUser));

        UserDetails adminDetails = userDetailsService.loadUserByUsername("admin@example.com");
        assertThat(adminDetails.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");

        User candidateUser = new User(
                UUID.randomUUID(),
                "cand@example.com",
                "$2a$10$hashedPassword",
                "Cand",
                "User",
                Role.CANDIDATE,
                null,
                null
        );
        when(userRepository.findByEmail("cand@example.com")).thenReturn(Optional.of(candidateUser));

        UserDetails candidateDetails = userDetailsService.loadUserByUsername("cand@example.com");
        assertThat(candidateDetails.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_CANDIDATE");
    }
}
