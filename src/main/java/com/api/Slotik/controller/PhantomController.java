package com.api.Slotik.controller;

import com.api.Slotik.dto.ApiResponse;
import com.api.Slotik.dto.PaymentDto;
import com.api.Slotik.dto.phantom.*;
import com.api.Slotik.model.Phantom.Payment;
import com.api.Slotik.model.WalletConnectLog;
import com.api.Slotik.service.PaymentService;
import com.api.Slotik.service.WalletService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/phantom")
public class PhantomController {

    private final WalletService walletService;

    private final PaymentService paymentService;

    public PhantomController(WalletService walletService, PaymentService paymentService) {
        this.walletService = walletService;
        this.paymentService = paymentService;
    }

    @PostMapping("/wallet/handle-connect")
    public ResponseEntity<ApiResponse<Void>> handleConnectWallet(@RequestBody WalletRequest request) {
        try {
            walletService.handleWalletConnection(request);
            return ResponseEntity.ok(new ApiResponse<>(false, "Wallet connected successfully", null));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, e.getMessage(), null));
        }
    }

    @GetMapping("/wallet/get-connect-link")
    public ResponseEntity<ApiResponse<ConnectLinkData>> getConnectLink(@RequestParam String uid) {
        try {
            ConnectLinkData data = walletService.getConnectLinkForWallet(uid);
            return ResponseEntity.ok(new ApiResponse<>(false, "Connect link generated", data));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, e.getMessage(), null));
        }
    }

    @GetMapping("/wallet/get-log")
    public ResponseEntity<ApiResponse<WalletConnectLog>> getWalletLog(@RequestParam String uid) {
        try {
            WalletConnectLog data = walletService.getWalletConnectLog(uid);
            return ResponseEntity.ok(new ApiResponse<>(false, "Found log with id: " + uid, data));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, e.getMessage(), null));
        }
    }

    @DeleteMapping("/wallet/delete")
    public ResponseEntity<ApiResponse<String>> deleteWallet(@RequestParam String uid) {
        try {
            walletService.deleteWallet(uid);
            return ResponseEntity.ok(new ApiResponse<>(false, "Wallet deleted for telegramId: " + uid, null));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, e.getMessage(), null));
        }
    }


    @PostMapping("/transaction/handle")
    public ResponseEntity<ApiResponse<Payment>> handleTransaction(@RequestBody UndecryptedTransaction transaction) {
        try {
            Payment payment = paymentService.handleTransaction(transaction);
            return ResponseEntity.ok(new ApiResponse<>(false, "Transaction processed", payment));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, e.getMessage(), null));
        }
    }

    @GetMapping("/transaction/{paymentId}")
    public ResponseEntity<ApiResponse<Payment>> getPayment(@PathVariable String paymentId) {
        try {
            Payment payment = paymentService.getPaymentById(paymentId);
            return ResponseEntity.ok(new ApiResponse<>(false, "Payment founded", payment));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, e.getMessage(), null));
        }
    }

    @PostMapping("/transaction/error")
    public ResponseEntity<ApiResponse<Payment>> handleErrorTransaction(@RequestBody ErrorTransaction transaction) {
        try {
            Payment payment = paymentService.handleErrorTransaction(transaction);
            return ResponseEntity.ok(new ApiResponse<>(false, "Transaction error", payment));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, e.getMessage(), null));
        }
    }


    @PostMapping("/transaction/create-payment")
    public ResponseEntity<ApiResponse<PaymentDto>> createPayment(@RequestBody PaymentRequest request) {
        try {
            PaymentDto payment = paymentService.createPayment(request);
            return ResponseEntity.ok(new ApiResponse<>(false, "Payment link created", payment));
        } catch (Exception e) {
            return ResponseEntity.ok(new ApiResponse<>(true, e.getMessage(), null));
        }
    }
}