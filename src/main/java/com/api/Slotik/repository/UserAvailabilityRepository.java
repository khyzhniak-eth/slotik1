package com.api.Slotik.repository;

import com.api.Slotik.model.UserAvailability;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface UserAvailabilityRepository extends CrudRepository<UserAvailability, String> {
    Optional<UserAvailability> findByCalendarId(String calendarId);
}

