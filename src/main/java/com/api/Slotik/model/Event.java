package com.api.Slotik.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Event {
    @Id
    @Column(unique = true, nullable = false)
    private String id = UUID.randomUUID().toString();

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String name;

    @Column(nullable = false)
    private LocalDateTime startDate;

    @Column(nullable = false)
    private LocalDateTime endDate;

    @Column(nullable = false)
    private Integer durationMinutes;

    @Column(columnDefinition = "LONGTEXT")
    private String receiverPublicKey;

    @Column(nullable = false)
    private Double price;

    @Column(columnDefinition = "LONGTEXT")
    private String comment;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String calendarId;

    @Column(nullable = false)
    private Long telegramId;
}
