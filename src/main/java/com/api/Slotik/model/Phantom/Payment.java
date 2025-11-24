package com.api.Slotik.model.Phantom;

import com.api.Slotik.model.Phantom.enums.PaymentStatus;
import com.api.Slotik.model.Phantom.enums.PaymentType;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "payments")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Payment {
    @Id
    @Column(unique = true, nullable = false)
    private String id = UUID.randomUUID().toString();

    @Column(nullable = false)
    private Long senderTelegramId;

    @Column(nullable = false)
    private String senderWallet;

    @Column(nullable = false)
    private String receiverWallet;

    @Column(nullable = false)
    private Double solAmount;

    private String eventId;

    @Column(columnDefinition = "LONGTEXT")
    private String userEmail;

    @ElementCollection
    @CollectionTable(name = "payment_guest_emails", joinColumns = @JoinColumn(name = "payment_id"))
    @Column(name = "guest_email")
    private List<String> guestEmail;

    @Column(columnDefinition = "LONGTEXT")
    private String summary;

    @Column(columnDefinition = "LONGTEXT")
    private String startDateTime;

    @Column(columnDefinition = "LONGTEXT")
    private String endDateTime;

    @Column(columnDefinition = "LONGTEXT")
    private String comment;

    @Column(columnDefinition = "LONGTEXT")
    private String bookingId;

    @Column(columnDefinition = "LONGTEXT")
    private String transaction;

    @Column(columnDefinition = "LONGTEXT")
    private String explorerUrl;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    private PaymentType type;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updateAt = LocalDateTime.now();

    private LocalDateTime confirmedAt;

    private LocalDateTime sentAt;

}
