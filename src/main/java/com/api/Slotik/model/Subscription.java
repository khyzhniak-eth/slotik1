package com.api.Slotik.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Subscription {
    @Id
    @Column(unique = true, nullable = false)
    private String id = UUID.randomUUID().toString();

    @Column(name = "telegram_id", unique = true, nullable = false)
    private Long telegramId;

    @Column(name = "expiry")
    private LocalDateTime expiry;
}
