package com.api.Slotik.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GoogleEventResponse {
    private String eventId;
    private String meetLink;
}
