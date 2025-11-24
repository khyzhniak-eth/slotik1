package com.api.Slotik.service;

import com.api.Slotik.model.EventBooking;
import com.api.Slotik.model.Event;
import com.api.Slotik.repository.EventBookingRepository;
import com.api.Slotik.repository.EventRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
@AllArgsConstructor
public class EventService {
    private final EventRepository eventRepository;
    private final EventBookingRepository eventBookingRepository;
    private final TelegramService telegramService;
    private final WalletService walletService;


    public Event createEvent(Event event) {
        if (event.getPrice() != null && event.getPrice() > 0) {
            try {
                var wallet = walletService.getActiveWalletByTelegramId(event.getTelegramId());
                if (wallet != null) {
                    event.setReceiverPublicKey(wallet.getWalletAddress());
                } else {
                    event.setReceiverPublicKey(null);
                }
            } catch (Exception e) {
                event.setReceiverPublicKey(null);
            }
            event.setPrice(event.getPrice());
        } else {
            event.setPrice(0.0);
            event.setReceiverPublicKey(null);
        }
        return eventRepository.save(event);
    }

    public Event updateEvent(String id, Event updatedEvent, Long telegramId) {
        Event existingEvent = eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));

        if (!existingEvent.getTelegramId().equals(telegramId)) {
            throw new RuntimeException("Access denied: this Event does not belong to the provided telegramId.");
        }

        try {
            var wallet = walletService.getActiveWalletByTelegramId(telegramId);
            if (wallet != null) {
                existingEvent.setReceiverPublicKey(wallet.getWalletAddress());
            } else {
                existingEvent.setReceiverPublicKey(null);
            }
        } catch (Exception e) {
            existingEvent.setReceiverPublicKey(null);
        }

        List<EventBooking> updated  = eventBookingRepository.findByEventId(updatedEvent.getId());

        for (EventBooking eventBooking : updated) {
            String telegramIdUser = eventBooking.getTelegramId().toString();
            telegramService.sendMeetingUpdate(telegramIdUser,
                    eventBooking.getSummary(),
                    formatLocalDateTime(eventBooking.getStartDateTime()),
                    eventBooking.getGoogleMeetLink(),
                    eventBooking.getGuestEmail());
        }

        existingEvent.setName(updatedEvent.getName());
        existingEvent.setStartDate(updatedEvent.getStartDate());
        existingEvent.setEndDate(updatedEvent.getEndDate());
        existingEvent.setDurationMinutes(updatedEvent.getDurationMinutes());
        existingEvent.setPrice(updatedEvent.getPrice());
        existingEvent.setComment(updatedEvent.getComment());
        existingEvent.setCalendarId(updatedEvent.getCalendarId());
        return eventRepository.save(existingEvent);
    }

    public void deleteEvent(String id, Long telegramId) {
        Event existingEvent = eventRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));

        if (!existingEvent.getTelegramId().equals(telegramId)) {
            throw new RuntimeException("Access denied: this Event does not belong to the provided telegramId.");
        }

        List<EventBooking> updated  = eventBookingRepository.findByEventId(id);

        for (EventBooking eventBooking : updated) {
            String telegramIdUser = eventBooking.getTelegramId().toString();
            telegramService.sendEventCancellation(telegramIdUser,
                    eventBooking.getSummary(),
                    formatLocalDateTime(eventBooking.getStartDateTime()),
                    eventBooking.getGuestEmail());
            eventBookingRepository.delete(eventBooking);
        }

        eventRepository.delete(existingEvent);

    }

    public List<Event> getAllEventsForTelegramId(Long telegramId) {
        return eventRepository.findByTelegramId(telegramId);
    }

    private String formatLocalDateTime(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy, HH:mm", new Locale("en"));
        return dateTime.format(formatter);
    }


    public Event getEventById(String id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + id));
    }

    public long countAllEventsByTelegramId(Long telegramId) {
        return eventRepository.countByTelegramId(telegramId);
    }
}
