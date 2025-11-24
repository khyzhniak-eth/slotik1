package com.api.Slotik.dto;

import lombok.Data;

@Data
public class SubscriptionLimitsDto {
    private int accountLimit;
    private int eventLimit;
}
