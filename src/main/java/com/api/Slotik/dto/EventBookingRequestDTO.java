package com.api.Slotik.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventBookingRequestDTO {
    private String eventId;
    private Long telegramId;
    private String summary;
    private String userEmail;
    private List<String> guestEmail;
    private String startDateTime;
    private String endDateTime;
    private String comment;
}
