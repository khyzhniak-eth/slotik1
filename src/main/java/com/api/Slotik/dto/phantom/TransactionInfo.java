package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TransactionInfo {
    private String phantomUrl;
    private String blockhash;
    private long lastValidBlockHeight;
    private long amount;
    private String from;
    private String to;
    private long createdAt;
    private long expiresAt;
}
