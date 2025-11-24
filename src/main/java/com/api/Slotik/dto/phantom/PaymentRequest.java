package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {
    private String telegramId;
    private String type;
    private String eventId;
    private String userEmail;
    private List<String> guestEmail;
    private String summary;
    private String startDateTime;
    private String endDateTime;
    private String comment;
}
