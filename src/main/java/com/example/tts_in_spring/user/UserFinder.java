package com.example.tts_in_spring.user;

import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserFinder {
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public User getUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User " + id + " not found"));
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public Optional<User> findByEmailAndDeletedAtIsNull(String email) {
        return userRepository.findByEmailAndDeletedAtIsNull(email);
    }

    // For confirming the password of a user who is already logged in (e.g. deleting their account).
    // Throws 400, not 401: a 401 would make the frontend treat the session as expired and log the user out.
    public User getUserByIdWithPasswordOrThrow(Long id, String password) {
        return userRepository.findById(id)
                .filter(u -> passwordEncoder.matches(password, u.getPassword()))
                .orElseThrow(() -> new GenericBadRequestException("Incorrect password"));
    }

    public User getUserByEmailWithPasswordOrThrow(String email, String password) {
        return userRepository.findByEmail(email.toLowerCase())
                .filter(u -> passwordEncoder.matches(password, u.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("Invalid Credentials"));
    }
}
