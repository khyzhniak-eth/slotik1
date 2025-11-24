package com.api.Slotik.controller;

import com.api.Slotik.dto.ApiResponse;
import com.api.Slotik.model.UserAvailability;
import com.api.Slotik.service.AuthService;
import com.api.Slotik.service.UserAvailabilityService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/account")
@AllArgsConstructor
public class AccountController {
    private final AuthService authService;
    private final UserAvailabilityService userAvailabilityService;

    @DeleteMapping("/deleteAccount/{accountId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteGoogleAccountById(@PathVariable String accountId) {
        try {
            boolean isDeleted = authService.deleteAccountById(accountId);

            if (isDeleted) {
                Map<String, Object> data = Map.of("accountId", accountId);
                return ResponseEntity.ok(new ApiResponse<>(false, "Account logout successfully", data));
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(true, "Account not found with ID: " + accountId, null));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(true, "Failed to delete account: " + e.getMessage(), null));
        }
    }

    @PutMapping("/availability/{calendarId}")
    public ResponseEntity<ApiResponse<UserAvailability>> updateAvailability(@PathVariable String calendarId, @RequestBody UserAvailability availability) {
        try {
            availability.setCalendarId(calendarId);
            UserAvailability updatedAvailability = userAvailabilityService.updateAvailability(availability);
            return ResponseEntity.ok(new ApiResponse<>(false, "Availability updated successfully", updatedAvailability));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(true, "Failed to update availability: " + e.getMessage(), null));
        }
    }

    @PutMapping("/availability/reset/{calendarId}")
    public ResponseEntity<ApiResponse<UserAvailability>> resetAvailability(@PathVariable String calendarId) {
        try {
            userAvailabilityService.resetUserAvailability(calendarId);
            return ResponseEntity.ok(new ApiResponse<>(false, "Availability reset successfully", null));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(true, "Failed to reset availability: " + e.getMessage(), null));
        }
    }

    @PostMapping("/setPrimary")
    public ResponseEntity<ApiResponse<Map<String, Object>>> setPrimaryAccount(
            @RequestParam String accountId,
            @RequestParam Long telegramId) {
        try {
            authService.setPrimaryAccount(accountId, telegramId);
            Map<String, Object> data = Map.of("accountId", accountId, "isPrimary", true);
            return ResponseEntity.ok(new ApiResponse<>(false, "Primary account set successfully", data));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ApiResponse<>(true, e.getMessage(), null));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(true, "Failed to set primary account: " + e.getMessage(), null));
        }
    }
}
