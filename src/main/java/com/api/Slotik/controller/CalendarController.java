package com.api.Slotik.controller;

import com.api.Slotik.service.CalendarService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/calendar")
@AllArgsConstructor
public class CalendarController {
    private final CalendarService calendarService;


    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getUserOwnedCalendars(@RequestParam("telegramId") Long telegramId) {
        Map<String, Object> response = new HashMap<>();
        try {

            Object calendars = calendarService.getAllUserCalendarsFromTelegramId(telegramId);
            response.put("error", false);
            response.put("message", "Calendars retrieved successfully");
            response.put("data", calendars);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error fetching calendars: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/getById")
    public ResponseEntity<Map<String, Object>> getCalendarById(@RequestParam("telegramId") Long telegramId, @RequestParam("calendarId") String calendarId) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (telegramId == null || calendarId == null || calendarId.isEmpty()) {
                response.put("error", true);
                response.put("message", "TelegramId and calendarId are required");
                response.put("data", null);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }

            Object calendar = calendarService.getCalendarById(telegramId, calendarId);
            if (calendar == null) {
                response.put("error", true);
                response.put("message", "Calendar not found with ID: " + calendarId);
                response.put("data", null);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            response.put("error", false);
            response.put("message", "Calendar retrieved successfully");
            response.put("data", calendar);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error fetching calendar by ID: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}