package com.api.Slotik.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TelegramMessageDTO {
    private String chat_id;
    private String text;
}
