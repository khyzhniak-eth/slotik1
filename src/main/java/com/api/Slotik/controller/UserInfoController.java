package com.api.Slotik.controller;

import com.api.Slotik.dto.SubscriptionDTO;
import com.api.Slotik.dto.SubscriptionLimitsDto;
import com.api.Slotik.dto.UserAvailabilityDTO;
import com.api.Slotik.dto.UserAvailableDto;
import com.api.Slotik.model.*;
import com.api.Slotik.model.Phantom.Wallet;
import com.api.Slotik.service.*;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/profile")
@AllArgsConstructor
public class UserInfoController {

    private final AuthService authService;
    private final SubscriptionService subscriptionService;
    private final UserAvailabilityService userAvailabilityService;
    private final WalletService walletService;
    private final EventService eventService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getUserProfile(@RequestParam("telegramId") Long telegramId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<GoogleAccount> googleAccounts = authService.getAllUsersForTelegramId(telegramId);
            List<Map<String, Object>> sanitizedGoogleAccounts = googleAccounts.stream()
                    .map(account -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("id", account.getId());
                        map.put("telegramId", account.getTelegramId());
                        map.put("name", account.getName());
                        map.put("picture", account.getPicture());
                        map.put("isPrimary", account.isPrimary());
                        map.put("email", account.getEmail());
                        return map;
                    })
                    .collect(Collectors.toList());

            Wallet userActiveWallet = walletService.getActiveWalletByTelegramId(telegramId);

            String walletPublicKey = userActiveWallet != null ? userActiveWallet.getWalletAddress() : null;
            LocalDateTime walletCreatedAt = userActiveWallet != null ? userActiveWallet.getCreatedAt() : null;

            Map<String, Object> wallet = new HashMap<>();
            wallet.put("publicKey", walletPublicKey);
            wallet.put("createdAt", walletCreatedAt);

            SubscriptionDTO subscription = subscriptionService.getCurrentSubscription(telegramId);

            UserAvailability availability = userAvailabilityService.getAvailabilityByCalendarId(authService.getPrimaryAccount(telegramId).getId());
            UserAvailabilityDTO availabilityDTO = userAvailabilityService.convertToDTO(availability);
            UserAvailableDto available = subscriptionService.getUserAvailable(telegramId);

            boolean isUserNotFound = sanitizedGoogleAccounts.isEmpty() && (subscription == null || "Free".equals(subscription.getStatus()));
            if (isUserNotFound) {
                response.put("error", true);
                response.put("message", "User not found");
                response.put("data", null);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            Map<String, Object> profileData = new HashMap<>();
            profileData.put("telegramId", telegramId);
            profileData.put("googleAccounts", sanitizedGoogleAccounts);
            profileData.put("wallet", wallet);
            profileData.put("subscription", subscription);
            profileData.put("availability", availabilityDTO);
            profileData.put("eventCreateAvailable", available.getAvailableEvents());
            profileData.put("accountAddedAvailable", available.getAvailableAccounts());

            response.put("error", false);
            response.put("message", "User profile retrieved successfully");
            response.put("data", profileData);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error retrieving user profile: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}