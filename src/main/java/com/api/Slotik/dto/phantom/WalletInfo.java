package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class WalletInfo {
    private String address;
    private String sessionToken;
    private String sharedSecret;
}
