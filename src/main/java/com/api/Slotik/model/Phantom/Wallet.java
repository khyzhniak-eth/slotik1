package com.api.Slotik.model.Phantom;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
public class Wallet {
    @Id
    private Long telegramId;
    private String walletAddress;
    @Column(length = 2048)
    private String sessionToken;
    @Column(length = 2048)
    private String sharedSecret;
    private LocalDateTime createdAt;
    private Boolean isActive;
}
