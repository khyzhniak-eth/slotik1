package com.api.Slotik.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BookingDto {
    private String id;

    private String type;

    private String eventId;
    private String eventName;
    private Double price;
    private Integer durationMinutes;
    private Long telegramId;
    private String userEmail;
    private String summary;
    private String guestEmail;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private String googleMeetLink;
    private String comment;
    private String googleEventId;
}
