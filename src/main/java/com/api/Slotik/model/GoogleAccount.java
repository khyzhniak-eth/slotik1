package com.api.Slotik.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class GoogleAccount {
    @Id
    @Column(unique = true, nullable = false)
    private String id = UUID.randomUUID().toString();

    @Column(name = "picture", nullable = false, columnDefinition = "LONGTEXT")
    private String picture;

    @Column(name = "name", nullable = false, columnDefinition = "LONGTEXT")
    private String name;

    @Column(name = "telegram_id", nullable = false)
    private Long telegramId;

    @Column(name = "is_primary", nullable = false)
    private boolean isPrimary;

    @Column(name = "email", unique = true, nullable = false, columnDefinition = "LONGTEXT")
    private String email;

    @Column(name = "access_token", columnDefinition = "LONGTEXT")
    private String accessToken;

    @Column(name = "logout")
    private Boolean logout;

    @Column(name = "refresh_token", nullable = false, columnDefinition = "LONGTEXT")
    private String refreshToken;

    @Column(name = "token_expiry")
    private LocalDateTime tokenExpiry;
}