package com.api.Slotik.service;

import com.api.Slotik.dto.ApiResponse;
import com.api.Slotik.dto.phantom.*;
import com.api.Slotik.model.Phantom.Wallet;
import com.api.Slotik.model.WalletConnectLog;
import com.api.Slotik.repository.WalletConnectLogRepository;
import com.api.Slotik.repository.WalletRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class WalletService {
    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private WalletConnectLogRepository walletConnectLogRepository;

    @Value("${phantom.connect.url}")
    private String phantomConnectUrl;

    @Value("${redirect.url}")
    private String redirectUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @Transactional
    public ApiResponse<WalletData> getDecryptWalletData(String data, String nonce, String phantomEncryptionPublicKey) {
        try {
            DecryptWalletRequest request = new DecryptWalletRequest(data, nonce, phantomEncryptionPublicKey);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<DecryptWalletRequest> entity = new HttpEntity<>(request, headers);

            String url = phantomConnectUrl + "/getDecryptWalletData";

            ParameterizedTypeReference<ApiResponse<WalletData>> responseType =
                    new ParameterizedTypeReference<ApiResponse<WalletData>>() {};

            ResponseEntity<ApiResponse<WalletData>> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, responseType
            );

            return response.getBody();

        } catch (Exception e) {
            return new ApiResponse<>(true, "Request failed: " + e.getMessage(), null);
        }
    }

    @Transactional
    public ConnectLinkData getConnectLinkForWallet(String uid) {
        try {
            Long telegramId = Long.parseLong(uid);

            WalletConnectLog connectLog = new WalletConnectLog();
            connectLog.setTelegramId(telegramId);
            connectLog.setSuccess(false);
            connectLog.setAction("LINK_GENERATED");
            WalletConnectLog savedLog = walletConnectLogRepository.save(connectLog);

            ConnectLinkRequest request = new ConnectLinkRequest(savedLog.getId(), redirectUrl + "/webapp/wallet/wallet-confirmation");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<ConnectLinkRequest> entity = new HttpEntity<>(request, headers);

            String url = phantomConnectUrl + "/getConnectLinkForWallet";


            ParameterizedTypeReference<ApiResponse<ConnectLinkData>> responseType =
                    new ParameterizedTypeReference<>() {};

            ResponseEntity<ApiResponse<ConnectLinkData>> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, responseType
            );


            assert response.getBody() != null;

            ConnectLinkData data = response.getBody().getData();
            data.setLogId(savedLog.getId());

            System.out.println("Connect link generated for telegram ID: " + telegramId + ", logId: " + savedLog.getId());
            return data;

        } catch (Exception e) {
            throw new RuntimeException("Request failed: " + e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public WalletConnectLog getWalletConnectLog(String id) {
        return walletConnectLogRepository.findById(id).orElseThrow();
    }

    @Transactional(readOnly = true)
    public Wallet getActiveWalletByTelegramId(Long telegramId) {
        return walletRepository.findByTelegramIdAndIsActiveTrue(telegramId).orElse(null);
    }

    public void handleWalletConnection(WalletRequest newWalletRequest) {
        WalletConnectLog walletConnectLog = walletConnectLogRepository.findById(newWalletRequest.getUid())
                .orElseThrow(() -> new RuntimeException("Wallet connect log not found with id: " + newWalletRequest.getUid()));

        walletConnectLog.setSuccess(false);
        walletConnectLog.setAction("CONNECTION_IN_PROGRESS");
        walletConnectLog = walletConnectLogRepository.saveAndFlush(walletConnectLog);
        System.out.println("Initial status saved: " + walletConnectLog.getAction());

        try {
            if (newWalletRequest.getData() == null || newWalletRequest.getData().trim().isEmpty() ||
                newWalletRequest.getNonce() == null || newWalletRequest.getNonce().trim().isEmpty() ||
                newWalletRequest.getPhantom_encryption_public_key() == null || newWalletRequest.getPhantom_encryption_public_key().trim().isEmpty()) {

                walletConnectLog.setAction("CONNECTION_CANCELLED");
                walletConnectLog.setSuccess(false);
                walletConnectLog = walletConnectLogRepository.saveAndFlush(walletConnectLog);
                System.out.println("CANCELLED status saved and flushed: " + walletConnectLog.getAction());

                WalletConnectLog checkLog = walletConnectLogRepository.findById(newWalletRequest.getUid()).orElse(null);
                System.out.println("Verification from DB: " + (checkLog != null ? checkLog.getAction() : "NOT FOUND"));

                throw new RuntimeException("User cancelled wallet connection");
            }

            ApiResponse<WalletData> decryptResponse = getDecryptWalletData(
                    newWalletRequest.getData(),
                    newWalletRequest.getNonce(),
                    newWalletRequest.getPhantom_encryption_public_key()
            );

            if (decryptResponse == null) {
                walletConnectLog.setAction("CONNECTION_FAILED");
                walletConnectLog.setSuccess(false);
                walletConnectLog = walletConnectLogRepository.saveAndFlush(walletConnectLog);
                throw new RuntimeException("No response from decryption service");
            }

            if (decryptResponse.isError()) {
                walletConnectLog.setAction("CONNECTION_FAILED");
                walletConnectLog.setSuccess(false);
                walletConnectLog = walletConnectLogRepository.saveAndFlush(walletConnectLog);
                throw new RuntimeException("Decryption failed: " + decryptResponse.getMessage());
            }

            if (decryptResponse.getData() == null || decryptResponse.getData().getWallet() == null) {
                walletConnectLog.setAction("CONNECTION_FAILED");
                walletConnectLog.setSuccess(false);
                walletConnectLog = walletConnectLogRepository.saveAndFlush(walletConnectLog);
                throw new RuntimeException("Invalid wallet data received");
            }

            WalletInfo walletInfo = decryptResponse.getData().getWallet();
            saveOrUpdateWallet(walletConnectLog.getTelegramId(), walletInfo);

            walletConnectLog.setSuccess(true);
            walletConnectLog.setAction("WALLET_CONNECTED");
            walletConnectLogRepository.save(walletConnectLog);
            System.out.println("Wallet connected successfully for telegram ID: " + walletConnectLog.getTelegramId());

        } catch (Exception e) {
            if ("CONNECTION_IN_PROGRESS".equals(walletConnectLog.getAction())) {
                walletConnectLog.setAction("CONNECTION_FAILED");
                walletConnectLog.setSuccess(false);
                walletConnectLog = walletConnectLogRepository.saveAndFlush(walletConnectLog);
            }
            System.err.println("Failed to process wallet connection for telegram ID: " + walletConnectLog.getTelegramId() + ", error: " + e.getMessage());
            throw new RuntimeException("Failed to process wallet connection: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void deleteWallet(String uid) {
        Long telegramId = null;
        WalletConnectLog deleteLog = null;

        try {
            telegramId = Long.parseLong(uid);
            deleteLog = new WalletConnectLog();
            deleteLog.setTelegramId(telegramId);
            deleteLog.setSuccess(false);
            deleteLog.setAction("WALLET_DELETE_INITIATED");
            deleteLog = walletConnectLogRepository.save(deleteLog);

            Wallet activeWallet = getActiveWalletByTelegramId(telegramId);

            if (activeWallet == null) {
                deleteLog.setAction("WALLET_DELETE_FAILED");
                deleteLog.setSuccess(false);
                System.err.println("No active wallet found for telegram ID: " + telegramId);
                throw new RuntimeException("No active wallet found for user");
            }

            System.out.println("Deleting wallet for telegram ID: " + telegramId + ", wallet address: " + activeWallet.getWalletAddress());
            walletRepository.delete(activeWallet);

            deleteLog.setAction("WALLET_DELETED");
            deleteLog.setSuccess(true);
            System.out.println("Wallet successfully deleted for telegram ID: " + telegramId);

        } catch (NumberFormatException e) {
            if (deleteLog != null) {
                deleteLog.setAction("WALLET_DELETE_FAILED");
                deleteLog.setSuccess(false);
            }
            System.err.println("Invalid telegram ID format: " + uid);
            throw new RuntimeException("Invalid telegram ID format", e);
        } catch (Exception e) {
            if (deleteLog != null) {
                deleteLog.setAction("WALLET_DELETE_FAILED");
                deleteLog.setSuccess(false);
            }
            System.err.println("Failed to delete wallet for uid: " + uid + ", error: " + e.getMessage());
            throw new RuntimeException("Failed to delete wallet", e);
        } finally {
            if (deleteLog != null) {
                walletConnectLogRepository.save(deleteLog);
            }
        }
    }

    @Transactional
    protected void saveOrUpdateWallet(Long telegramId, WalletInfo walletInfo) {
        Optional<Wallet> existing = walletRepository.findById(telegramId);
        Wallet wallet;

        if (existing.isPresent()) {
            wallet = existing.get();
            wallet.setWalletAddress(walletInfo.getAddress());
            wallet.setSessionToken(walletInfo.getSessionToken());
            wallet.setSharedSecret(walletInfo.getSharedSecret());
            wallet.setCreatedAt(LocalDateTime.now());
            wallet.setIsActive(true);
        } else {
            wallet = new Wallet();
            wallet.setTelegramId(telegramId);
            wallet.setWalletAddress(walletInfo.getAddress());
            wallet.setSessionToken(walletInfo.getSessionToken());
            wallet.setSharedSecret(walletInfo.getSharedSecret());
            wallet.setCreatedAt(LocalDateTime.now());
            wallet.setIsActive(true);
        }

        walletRepository.save(wallet);
    }
}
