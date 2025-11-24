package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UndecryptedTransaction {
    private String paymentId;
    private String data;
    private String nonce;
}
