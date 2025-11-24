package com.api.Slotik.repository;

import com.api.Slotik.model.Event;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface EventRepository extends CrudRepository<Event, String> {
    List<Event> findByTelegramId(Long telegramId);
    long countByEndDateAfterAndTelegramId(LocalDateTime date, Long telegramId);
    long countByTelegramId(Long telegramId);
}
