package com.api.Slotik.controller;

import com.api.Slotik.dto.ApiResponse;
import com.api.Slotik.service.AuthService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@AllArgsConstructor
public class AuthController {

    private final AuthService authService;

    @GetMapping("/oauth")
    public ResponseEntity<ApiResponse<Object>> initiateGoogleAuth(@RequestParam("telegramId") Long telegramId) {
        try {
            String googleOAuthUrl = authService.getGoogleOAuthUrl(telegramId);
            return ResponseEntity.ok(new ApiResponse<>(false, "Google OAuth URL generated successfully", Map.of("oauthUrl", googleOAuthUrl)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ApiResponse<>(false, "Failed to generate OAuth URL: " + e.getMessage(), null));
        }
    }

    @PostMapping("/oauth/callback")
    public ResponseEntity<ApiResponse<Map<String, Object>>> handleGoogleCallback(
            @RequestParam("code") String code,
            @RequestParam(value = "state", required = false) String state) {
        try {
            String email = authService.processGoogleCallback(code, state);
            boolean isFirstAccount = authService.isFirstAccount(Long.parseLong(state));
            Map<String, Object> data = Map.of(
                "email", email,
                "isFirstAccount", isFirstAccount
            );
            return ResponseEntity.ok(new ApiResponse<>(false, "Authorization successful", data));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiResponse<>(true, "Authorization failed: " + e.getMessage(), null));
        } catch (IOException | InterruptedException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(true, "Internal error during authorization: " + e.getMessage(), null));
        }
    }

    @GetMapping("/calendar/timezone")
    public ResponseEntity<ApiResponse<String>> getCalendarTimeZone(@RequestParam("accountId") String accountId) {
        try {
            String timeZone = authService.getCalendarTimeZone(accountId);
            if (timeZone == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(true, "Time zone not found for accountId: " + accountId, null));
            }
            return ResponseEntity.ok(new ApiResponse<>(false, "Time zone retrieved", timeZone));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(true, "Failed to get time zone: " + e.getMessage(), null));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(true, "Internal error while fetching time zone: " + e.getMessage(), null));
        }
    }
}