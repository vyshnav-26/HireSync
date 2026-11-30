package com.hiresync.repository;

import com.hiresync.model.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for {@link User} entity management.
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Look up a user by email address.
     *
     * @param email user's email address
     * @return an Optional containing the User if found, or empty Optional
     */
    Optional<User> findByEmail(String email);

    /**
     * Check if a user with the specified email address exists.
     *
     * @param email user's email address
     * @return true if a user exists with the given email, false otherwise
     */
    boolean existsByEmail(String email);
}
