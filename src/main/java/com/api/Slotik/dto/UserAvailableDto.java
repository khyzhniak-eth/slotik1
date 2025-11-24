package com.api.Slotik.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserAvailableDto {
    private int availableAccounts;
    private int availableEvents;
}
