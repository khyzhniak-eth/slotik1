package com.api.Slotik.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class EventBooking {
    @Id
    @Column(unique = true, nullable = false)
    private String id = UUID.randomUUID().toString();

    @Column(nullable = false)
    private String eventId;

    @Column(columnDefinition = "LONGTEXT")
    private String eventName;

    @Column
    private Double price;

    @Column
    private Integer durationMinutes;

    @Column(nullable = false)
    private Long telegramId;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String userEmail;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String summary;

    @Column(columnDefinition = "LONGTEXT")
    private String guestEmail;

    @Column(nullable = false)
    private LocalDateTime startDateTime;

    @Column(nullable = false)
    private LocalDateTime endDateTime;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String googleMeetLink;

    @Column(columnDefinition = "LONGTEXT")
    private String comment;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String googleEventId;

    @Column(columnDefinition = "LONGTEXT")
    private String timeZone;
}
