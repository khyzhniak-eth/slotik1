package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TransactionResult {
    private String signature;
    private String status;
    private String explorerUrl;
    private String sentAt;
    private Object confirmationError;
}
