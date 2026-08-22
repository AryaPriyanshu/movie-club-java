package com.movieclub.api.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 50) private String username;
    @Column(nullable = false, unique = true, length = 255) private String email;
    @Column(name = "password_hash", nullable = false, length = 255) private String passwordHash;
    @Column(length = 500) private String bio;
    @Column(name = "avatar_url", length = 1000) private String avatarUrl;
    @Column(name = "email_verified", nullable = false) private boolean emailVerified = true;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    protected User() {}

    public User(String username, String email, String passwordHash) {
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.emailVerified = false;
    }

    public void updateProfile(String username, String email, String bio, String avatarUrl) {
        this.username = username;
        this.email = email;
        this.bio = bio;
        this.avatarUrl = avatarUrl;
    }

    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void markEmailVerified() { this.emailVerified = true; }
    public void requireEmailVerification() { this.emailVerified = false; }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getBio() { return bio; }
    public String getAvatarUrl() { return avatarUrl; }
    public boolean isEmailVerified() { return emailVerified; }
    public Instant getCreatedAt() { return createdAt; }
}
