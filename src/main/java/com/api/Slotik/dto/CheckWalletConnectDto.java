package com.api.Slotik.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CheckWalletConnectDto {
    private String telegramId;
    private boolean success;
}
