package com.movieclub.api.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {
    private final UserRepository userRepository;
    private final AvatarStorageService avatars;
    private final AuthService authService;
    private final AccountVerificationService verificationService;

    public MeController(UserRepository userRepository, AvatarStorageService avatars, AuthService authService,
                        AccountVerificationService verificationService) {
        this.userRepository = userRepository;
        this.avatars = avatars;
        this.authService = authService;
        this.verificationService = verificationService;
    }

    @GetMapping
    public AuthResponse me(@AuthenticationPrincipal Jwt jwt) { return response(find(Long.valueOf(jwt.getSubject()))); }

    @PutMapping
    @Transactional
    public AuthResponse update(@AuthenticationPrincipal Jwt jwt, @RequestBody UpdateProfileRequest request) {
        Long id = Long.valueOf(jwt.getSubject());
        User user = find(id);
        String username = request.username() == null ? "" : request.username().trim();
        String email = request.email() == null ? "" : request.email().trim().toLowerCase();
        String bio = request.bio() == null ? "" : request.bio().trim();
        String avatar = user.getAvatarUrl() == null ? "" : user.getAvatarUrl();
        if (username.length() < 3 || username.length() > 50 || !username.matches("[A-Za-z0-9._-]+")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must be 3–50 letters, numbers, dots, underscores or hyphens.");
        }
        if (!StringUtils.hasText(email) || email.length() > 255 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email address.");
        }
        if (bio.length() > 500) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bio must be 500 characters or fewer.");
        if (userRepository.existsByUsernameIgnoreCaseAndIdNot(username, id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is already taken.");
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "That email is already in use.");

        boolean emailChanged = !user.getEmail().equalsIgnoreCase(email);
        user.updateProfile(username, email, bio, avatar);
        if (emailChanged) user.requireEmailVerification();
        User saved = userRepository.saveAndFlush(user);
        if (emailChanged) verificationService.issue(saved, false);
        return response(saved);
    }

    @PostMapping("/avatar")
    public AuthResponse uploadAvatar(@AuthenticationPrincipal Jwt jwt, @RequestParam("file") MultipartFile file) {
        Long id = Long.valueOf(jwt.getSubject());
        User user = find(id);
        String previous = user.getAvatarUrl();
        String url = avatars.save(id, file);
        user.updateProfile(user.getUsername(), user.getEmail(), user.getBio(), url);
        AuthResponse saved = response(userRepository.save(user));
        if (previous != null && !previous.equals(url)) avatars.deleteManaged(previous);
        return saved;
    }

    @DeleteMapping("/avatar")
    public AuthResponse removeAvatar(@AuthenticationPrincipal Jwt jwt) {
        User user = find(Long.valueOf(jwt.getSubject()));
        String previous = user.getAvatarUrl();
        user.updateProfile(user.getUsername(), user.getEmail(), user.getBio(), "");
        AuthResponse saved = response(userRepository.save(user));
        avatars.deleteManaged(previous);
        return saved;
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteAccount(@AuthenticationPrincipal Jwt jwt, @RequestBody DeleteAccountRequest request) {
        User user = find(Long.valueOf(jwt.getSubject()));
        if (!"DELETE".equals(request.confirmation())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type DELETE to confirm account deletion.");
        }
        if (!authService.passwordMatches(user, request.password())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Password is incorrect.");
        }
        String avatar = user.getAvatarUrl();
        userRepository.delete(user);
        userRepository.flush();
        avatars.deleteManaged(avatar);
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private AuthResponse response(User user) {
        return new AuthResponse(user.getId(), user.getUsername(), user.getEmail(), user.getBio(), user.getAvatarUrl(),
                user.isEmailVerified(), null, null);
    }
}
