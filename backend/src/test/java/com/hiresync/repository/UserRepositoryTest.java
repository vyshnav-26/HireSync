package com.hiresync.repository;

import com.hiresync.model.entity.User;
import com.hiresync.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User(
                "jane.doe@example.com",
                "$2a$10$hashedPasswordHere123456",
                "Jane",
                "Doe",
                Role.RECRUITER
        );
    }

    @Test
    @DisplayName("Should successfully persist user with generated UUID and timestamps")
    void save_ShouldPersistUserAndGenerateIdAndTimestamps() {
        User savedUser = userRepository.saveAndFlush(sampleUser);

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getUpdatedAt()).isNotNull();
        assertThat(savedUser.getRole()).isEqualTo(Role.RECRUITER);
        assertThat(savedUser.getEmail()).isEqualTo("jane.doe@example.com");
    }

    @Test
    @DisplayName("Should find user by email when user exists")
    void findByEmail_WhenUserExists_ShouldReturnUser() {
        userRepository.saveAndFlush(sampleUser);

        Optional<User> found = userRepository.findByEmail("jane.doe@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getFirstName()).isEqualTo("Jane");
        assertThat(found.get().getLastName()).isEqualTo("Doe");
    }

    @Test
    @DisplayName("Should return empty Optional when user with email does not exist")
    void findByEmail_WhenUserDoesNotExist_ShouldReturnEmpty() {
        Optional<User> found = userRepository.findByEmail("nonexistent@example.com");

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should return true when checking existsByEmail for existing email")
    void existsByEmail_WhenUserExists_ShouldReturnTrue() {
        userRepository.saveAndFlush(sampleUser);

        boolean exists = userRepository.existsByEmail("jane.doe@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when checking existsByEmail for non-existent email")
    void existsByEmail_WhenUserDoesNotExist_ShouldReturnFalse() {
        boolean exists = userRepository.existsByEmail("nobody@example.com");

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should default role to CANDIDATE when instantiated without specifying role")
    void user_DefaultRoleIsCandidate() {
        User candidateUser = new User();
        candidateUser.setEmail("candidate@example.com");
        candidateUser.setPasswordHash("pass123");
        candidateUser.setFirstName("Alex");
        candidateUser.setLastName("Smith");

        User saved = userRepository.saveAndFlush(candidateUser);

        assertThat(saved.getRole()).isEqualTo(Role.CANDIDATE);
    }

    @Test
    @DisplayName("Should throw DataIntegrityViolationException when duplicate email is persisted")
    void save_DuplicateEmail_ShouldThrowException() {
        userRepository.saveAndFlush(sampleUser);

        User duplicateUser = new User(
                "jane.doe@example.com",
                "$2a$10$anotherHashedPassword",
                "Janet",
                "Doe",
                Role.CANDIDATE
        );

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicateUser))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Should update updatedAt timestamp when user entity is modified")
    void update_ShouldUpdateUpdatedAtTimestamp() throws InterruptedException {
        User savedUser = userRepository.saveAndFlush(sampleUser);
        Instant initialCreatedAt = savedUser.getCreatedAt();
        Instant initialUpdatedAt = savedUser.getUpdatedAt();

        Thread.sleep(20);

        savedUser.setFirstName("Janet");
        User updatedUser = userRepository.saveAndFlush(savedUser);
        entityManager.refresh(updatedUser);

        assertThat(updatedUser.getCreatedAt()).isEqualTo(initialCreatedAt);
        assertThat(updatedUser.getUpdatedAt()).isAfterOrEqualTo(initialUpdatedAt);
        assertThat(updatedUser.getFirstName()).isEqualTo("Janet");
    }
}
