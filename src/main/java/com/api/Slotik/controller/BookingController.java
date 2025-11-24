package com.api.Slotik.controller;

import com.api.Slotik.dto.BookingDto;
import com.api.Slotik.model.EventBooking;
import com.api.Slotik.dto.EventBookingRequestDTO;
import com.api.Slotik.service.EventBookingService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/booking")
@AllArgsConstructor
public class BookingController {

    private final EventBookingService eventBookingService;

    @GetMapping("/available-slots")
    public ResponseEntity<Map<String, Object>> getAvailableSlotsSorted(@RequestParam("eventId") String eventId, @RequestParam("accountIdBookingUser") String accountIdBookingUser) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (eventId == null) {
                response.put("error", true);
                response.put("message", "EventId is required");
                response.put("data", null);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }
            List<Map<String, Object>> availableSlots = eventBookingService.getSortedAvailableSlots(eventId, accountIdBookingUser);
            response.put("error", false);
            response.put("message", "Available slots retrieved successfully");
            response.put("data", availableSlots);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error calculating available slots: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createBooking(@RequestBody EventBookingRequestDTO request) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (request == null) {
                response.put("error", true);
                response.put("message", "Invalid booking request data");
                response.put("data", null);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            EventBooking eventBooking = eventBookingService.createBooking(request);
            response.put("error", false);
            response.put("message", "Booking created successfully");
            response.put("data", Map.of("bookingId", eventBooking.getId()));
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (GeneralSecurityException | IOException e) {
            response.put("error", true);
            response.put("message", "Error creating booking: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getAllBookings(@RequestParam Long telegramId) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (telegramId == null) {
                response.put("error", true);
                response.put("message", "TelegramId is required");
                response.put("data", null);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }
            List<BookingDto> bookings = eventBookingService.getAllEventsFromAllCalendarsAsBooking(telegramId);
            response.put("error", false);
            response.put("message", "Bookings retrieved successfully");
            response.put("data", bookings);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error retrieving bookings: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getEventBookingById(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        try {
            EventBooking data = eventBookingService.getBookingById(id);
            response.put("error", false);
            response.put("message", "EventBooking  retrieved successfully");
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error retrieving eventBooking : " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateBooking(@PathVariable String id, @RequestBody EventBookingRequestDTO request) {
        Map<String, Object> response = new HashMap<>();
        try {
            EventBooking updatedBooking = eventBookingService.updateBooking(id, request);
            response.put("error", false);
            response.put("message", "Booking updated successfully");
            response.put("data", updatedBooking);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error updating booking: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}