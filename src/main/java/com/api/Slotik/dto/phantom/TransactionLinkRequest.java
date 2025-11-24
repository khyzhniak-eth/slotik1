package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TransactionLinkRequest {
    private String fromWallet;
    private String toWallet;
    private long lamports;
    private String sessionToken;
    private String sharedSecretBase58;
    private String redirectUrl;
}
