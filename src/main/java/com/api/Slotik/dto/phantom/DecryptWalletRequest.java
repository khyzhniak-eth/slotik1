package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DecryptWalletRequest {
    private String data;
    private String nonce;
    private String phantom_encryption_public_key;
}
