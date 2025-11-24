package com.api.Slotik.dto.phantom;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class WalletData {
    private WalletInfo wallet;
    private String connectedAt;
}
