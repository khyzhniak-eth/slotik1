package com.api.Slotik.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Entity
public class WalletConnectLog {
    @Id
    @Column(unique = true, nullable = false)
    private String id = UUID.randomUUID().toString();

    private Long telegramId;
    private Boolean success;
    private String action;
    private LocalDateTime createdAt = LocalDateTime.now();
}
