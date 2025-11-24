package com.api.Slotik.repository;

import com.api.Slotik.model.EventBooking;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface EventBookingRepository extends CrudRepository<EventBooking, String> {
    List<EventBooking> findByTelegramId(Long telegramId);

    List<EventBooking> findByEventId(String eventId);
    List<EventBooking> findByEventIdAndStartDateTimeAndEndDateTime(String eventId, LocalDateTime startDateTime, LocalDateTime endDateTime);
}
