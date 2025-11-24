package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class SendTransactionRequest {
    private String data;
    private String nonce;
    private String sharedSecretBase58;
    private boolean access;
}
