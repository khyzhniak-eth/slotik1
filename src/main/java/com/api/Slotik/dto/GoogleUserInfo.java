package com.api.Slotik.dto;

import lombok.Data;

@Data
public class GoogleUserInfo {
    private String sub;
    private String email;
    private String name;
    private String picture;
    private Long telegramId;
}
