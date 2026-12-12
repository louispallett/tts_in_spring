package com.example.tts_in_spring.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByEmailAndDeletedAtIsNull(String email);

    // Empty if the user doesn't exist, is deleted, or the token is from before a password change.
    @Query("SELECT u.role FROM User u " +
            "WHERE u.id = :id AND u.tokenVersion = :tokenVersion AND u.deletedAt IS NULL")
    Optional<Role> findActiveRole(@Param("id") Long id, @Param("tokenVersion") int tokenVersion);
}
