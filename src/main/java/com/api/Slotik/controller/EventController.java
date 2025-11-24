package com.api.Slotik.controller;

import com.api.Slotik.model.Event;
import com.api.Slotik.service.EventService;
import com.api.Slotik.service.SubscriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/event")
public class EventController {
    private final EventService eventService;
    private final SubscriptionService subscriptionService;

    public EventController(EventService eventService, SubscriptionService subscriptionService) {
        this.eventService = eventService;
        this.subscriptionService = subscriptionService;
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createEvent(@RequestBody Event event) {
        Map<String, Object> response = new HashMap<>();
        try {
            Long telegramId = event.getTelegramId();

            int limitEvent = subscriptionService.getSubscriptionLimits(telegramId).getEventLimit();
            int eventCount = eventService.getAllEventsForTelegramId(telegramId).size();

            if (limitEvent <= eventCount) {
                response.put("error", true);
                response.put("message", "Event  limit exceeded");
                response.put("data", null);
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            Event createdEvent = eventService.createEvent(event);
            response.put("error", false);
            response.put("message", "Event  created successfully");
            response.put("data", createdEvent);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error creating event : " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<Map<String, Object>> updateEvent(@PathVariable String id,
                                                           @RequestBody Event updatedEvent,
                                                           @RequestParam Long telegramId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Event event = eventService.updateEvent(id, updatedEvent, telegramId);
            response.put("error", false);
            response.put("message", "Event  updated successfully");
            response.put("data", event);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error updating event : " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Map<String, Object>> deleteEvent(@PathVariable String id, @RequestParam Long telegramId) {
        Map<String, Object> response = new HashMap<>();
        try {
            eventService.deleteEvent(id, telegramId);
            response.put("error", false);
            response.put("message", "Event deleted successfully");
            response.put("data", Map.of("id", id));
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error deleting event: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getAllEventsForTelegramId(@RequestParam Long telegramId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Event> events = eventService.getAllEventsForTelegramId(telegramId);
            response.put("error", false);
            response.put("message", "Event s retrieved successfully");
            response.put("data", events);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error retrieving event s: " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getEventById(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Event event = eventService.getEventById(id);
            response.put("error", false);
            response.put("message", "Event  retrieved successfully");
            response.put("data", event);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("error", true);
            response.put("message", "Error retrieving event : " + e.getMessage());
            response.put("data", null);
            return ResponseEntity.internalServerError().body(response);
        }
    }
}