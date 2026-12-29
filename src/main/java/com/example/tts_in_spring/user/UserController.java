package com.example.tts_in_spring.user;

import com.example.tts_in_spring.auth.AuthService;
import com.example.tts_in_spring.security.UserPrincipal;
import com.example.tts_in_spring.user.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpHeaders;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;
    private final AuthService authService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getAll() {
        return ResponseEntity.ok(userService.getAll());
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> get(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(userService.getById(principal.userId()));
    }

    @PostMapping
    public ResponseEntity<UserResponseLite> create(
            @Valid @RequestBody UserRequest userRequest,
            @RequestHeader(value = "X-Real-IP", required = false) String realIp,
            HttpServletRequest httpServletRequest
    ) {
        String clientIp = realIp != null ? realIp : httpServletRequest.getRemoteAddr();
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(userRequest, clientIp));
    }

    @PutMapping("/update-details")
    public ResponseEntity<UserResponseLite> updateDetails(
            @Valid @RequestBody UserUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal principal)
    {
        return ResponseEntity.ok(userService.updateDetails(principal.userId(), request));
    }

    @PatchMapping("/update-email-preferences")
    public ResponseEntity<UserResponseLite> updateEmailPreferences(
            @Valid @RequestBody UserEmailPreferencesRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(userService.updateEmailPreferences(principal.userId(), request));
    }

    @PatchMapping("/update-password")
    public ResponseEntity<UserResponseLite> updatePassword(
            @Valid @RequestBody UserUpdatePasswordRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        UserResponseLite updatedUser = userService.updatePassword(principal.userId(), request);
        String token = authService.issueToken(principal.userId());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, authService.createSessionCookie(token).toString())
                .body(updatedUser);
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(
            @Valid @RequestBody DeleteRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        userService.delete(request, principal.userId());
        return ResponseEntity.noContent().build();
    }
}
