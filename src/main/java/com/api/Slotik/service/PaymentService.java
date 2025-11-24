package com.api.Slotik.service;

import com.api.Slotik.dto.ApiResponse;
import com.api.Slotik.dto.EventBookingRequestDTO;
import com.api.Slotik.dto.PaymentDto;
import com.api.Slotik.dto.phantom.*;
import com.api.Slotik.model.EventBooking;
import com.api.Slotik.model.Event;
import com.api.Slotik.model.Phantom.Payment;
import com.api.Slotik.model.Phantom.Wallet;
import com.api.Slotik.model.Phantom.enums.PaymentStatus;
import com.api.Slotik.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.UUID;

import static com.api.Slotik.model.Phantom.enums.PaymentType.BOOKING;
import static com.api.Slotik.model.Phantom.enums.PaymentType.SUBSCRIPTION;

@Service
public class PaymentService {
    private final WalletService walletService;
    private final EventBookingService eventBookingService;
    private final EventService eventService;
    private final RestTemplate restTemplate = new RestTemplate();
    private final PaymentRepository paymentRepository;
    private final SubscriptionService subscriptionService;
    private final CurrencyConversionService currencyConversionService;

    @Value("${redirect.url}")
    private String redirectUrl;

    @Value("${phantom.connect.url}")
    private String phantomConnectUrl;

    @Value("${phantom.admin.wallet}")
    private String adminWallet;

    public PaymentService(WalletService walletService, EventBookingService eventBookingService,
                          EventService eventService, PaymentRepository paymentRepository, SubscriptionService subscriptionService, CurrencyConversionService currencyConversionService) {
        this.walletService = walletService;
        this.eventBookingService = eventBookingService;
        this.eventService = eventService;
        this.paymentRepository = paymentRepository;
        this.subscriptionService = subscriptionService;
        this.currencyConversionService = currencyConversionService;
    }

    public PaymentDto createPayment(PaymentRequest request) {
        Payment payment = new Payment();
        payment.setId(UUID.randomUUID().toString());
        payment.setSenderTelegramId(Long.parseLong(request.getTelegramId()));

        Wallet senderWallet = walletService.getActiveWalletByTelegramId(Long.parseLong(request.getTelegramId()));
        payment.setSenderWallet(senderWallet.getWalletAddress());

        switch (request.getType()) {
            case "BOOKING" -> {
                payment.setType(BOOKING);
                Event event = eventService.getEventById(request.getEventId());
                payment.setEventId(event.getId());
                payment.setUserEmail(request.getUserEmail());
                payment.setGuestEmail(request.getGuestEmail());
                payment.setSummary(request.getSummary());
                payment.setStartDateTime(request.getStartDateTime());
                payment.setEndDateTime(request.getEndDateTime());
                payment.setComment(request.getComment());
                payment.setSolAmount(currencyConversionService.convertUsdToSolana(event.getPrice()));
                payment.setReceiverWallet(event.getReceiverPublicKey());

            }
            case "SUBSCRIPTION" -> {
                payment.setType(SUBSCRIPTION);
                payment.setReceiverWallet(adminWallet);
                payment.setSolAmount(0.25);
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment type");
        }

        ApiResponse<TransactionLinkData> linkResponse = getLinkForTransaction(
                payment.getSenderWallet(),
                payment.getReceiverWallet(),
                String.valueOf(solToLamports(payment.getSolAmount())),
                senderWallet.getSessionToken(),
                senderWallet.getSharedSecret(),
                redirectUrl + "/webapp/payment/payment-confirmation?paymentId=" + payment.getId() + "&telegramId=" + request.getTelegramId()
        );

        if (linkResponse.getData() == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to create transaction link: " + linkResponse.getMessage());
        }

        String link = linkResponse.getData().getTransaction().getPhantomUrl();
        if (link == null || link.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create transaction link");
        }

        paymentRepository.save(payment);
        return new PaymentDto(payment.getId(), link);
    }

    public Payment getPaymentById(String paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    public ApiResponse<TransactionResultData> decryptAndSendTransaction(String data, String nonce,
                                                                        String sharedSecretBase58, boolean access) {
        try {
            SendTransactionRequest request = new SendTransactionRequest(data, nonce, sharedSecretBase58, access);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<SendTransactionRequest> entity = new HttpEntity<>(request, headers);

            String url = phantomConnectUrl + "/decrypt-and-send-transaction";

            ParameterizedTypeReference<ApiResponse<TransactionResultData>> responseType =
                    new ParameterizedTypeReference<>() {
                    };

            ResponseEntity<ApiResponse<TransactionResultData>> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, responseType
            );

            return response.getBody();

        } catch (Exception e) {
            return new ApiResponse<>(true, "Request failed: " + e.getMessage(), null);
        }
    }

    private ApiResponse<TransactionLinkData> getLinkForTransaction(String fromWallet, String toWallet,
                                                                   String lamports, String sessionToken,
                                                                   String sharedSecretBase58, String redirectUrl) {
        try {
            TransactionLinkRequest request = new TransactionLinkRequest(
                    fromWallet, toWallet, Long.parseLong(lamports), sessionToken, sharedSecretBase58, redirectUrl
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<TransactionLinkRequest> entity = new HttpEntity<>(request, headers);

            String url = phantomConnectUrl + "/getLinkForTransaction";


            ParameterizedTypeReference<ApiResponse<TransactionLinkData>> responseType =
                    new ParameterizedTypeReference<>() {
                    };

            ResponseEntity<ApiResponse<TransactionLinkData>> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, responseType
            );

            return response.getBody();

        } catch (Exception e) {
            return new ApiResponse<>(true, "Request failed: " + e.getMessage(), null);
        }
    }

    public Payment handleTransaction(UndecryptedTransaction transaction) {
        try {
            Payment payment = paymentRepository.findById(transaction.getPaymentId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

            if (transaction.getData() == null || transaction.getData().trim().isEmpty() ||
                transaction.getNonce() == null || transaction.getNonce().trim().isEmpty()) {

                payment.setStatus(PaymentStatus.CANCELLED);
                payment.setUpdateAt(LocalDateTime.now());
                paymentRepository.save(payment);
                System.out.println("Transaction cancelled for payment ID: " + transaction.getPaymentId());
                return payment;
            }

            Wallet senderWallet = walletService.getActiveWalletByTelegramId(payment.getSenderTelegramId());
            boolean access = getAccessForTransaction(payment);

            ApiResponse<TransactionResultData> response = decryptAndSendTransaction(
                    transaction.getData(),
                    transaction.getNonce(),
                    senderWallet.getSharedSecret(),
                    access
            );

            if (response.getData() != null && response.getData().getTransaction() != null) {
                TransactionResult result = response.getData().getTransaction();
                payment = updatePaymentStatus(payment, result);
            }

            return payment;
        } catch (Exception e) {
            throw new RuntimeException("Failed to process transaction", e);
        }
    }

    public Payment handleErrorTransaction(ErrorTransaction errorTransaction) {
        try {
            Payment payment = paymentRepository.findById(errorTransaction.getPaymentId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

            payment.setStatus(PaymentStatus.FAILED);

            paymentRepository.save(payment);

            return payment;
        } catch (Exception e) {
            throw new RuntimeException("Failed to process transaction", e);
        }
    }

    private boolean getAccessForTransaction(Payment payment) {
        return payment != null && payment.getStatus().equals(PaymentStatus.PENDING);
    }

    private Long solToLamports(Double sol) {
        return (long) (sol * 1_000_000_000L);
    }

    private Payment updatePaymentStatus(Payment payment, TransactionResult result) throws Exception {
        switch (result.getStatus()) {
            case "finalized", "confirmed" -> {
                payment.setStatus(PaymentStatus.COMPLETED);

                switch (payment.getType()) {
                    case BOOKING -> {
                        EventBookingRequestDTO newBooking = new EventBookingRequestDTO(payment.getEventId(), payment.getSenderTelegramId(),
                                payment.getSummary(), payment.getUserEmail(), payment.getGuestEmail(),
                                payment.getStartDateTime(), payment.getEndDateTime(), payment.getComment());

                        EventBooking eventBooking = eventBookingService.createBooking(newBooking);
                        payment.setBookingId(String.valueOf(eventBooking.getId()));
                    }
                    case SUBSCRIPTION -> subscriptionService.addPremium(payment.getSenderTelegramId());
                }

                payment.setTransaction(result.getSignature());
                payment.setExplorerUrl(result.getExplorerUrl());
                payment.setConfirmedAt(LocalDateTime.now());
            }
            case "failed" -> {
                payment.setStatus(PaymentStatus.FAILED);
            }
            case "cancelled" -> {
                payment.setStatus(PaymentStatus.CANCELLED);
            }
        }

        payment.setUpdateAt(LocalDateTime.now());

        return paymentRepository.save(payment);
    }

}