package com.api.Slotik.service;

import com.api.Slotik.dto.DayAvailabilityDTO;
import com.api.Slotik.model.UserAvailability;
import com.api.Slotik.dto.UserAvailabilityDTO;
import com.api.Slotik.repository.UserAvailabilityRepository;
import org.springframework.stereotype.Service;

@Service
public class UserAvailabilityService {

    private final UserAvailabilityRepository userAvailabilityRepository;

    public UserAvailabilityService(UserAvailabilityRepository userAvailabilityRepository) {
        this.userAvailabilityRepository = userAvailabilityRepository;
    }

    public UserAvailability getAvailabilityByCalendarId(String calendarId) {
        return userAvailabilityRepository.findByCalendarId(calendarId).orElse(null);
    }

    public UserAvailability updateAvailability(UserAvailability availability) {
        UserAvailability existingAvailability = userAvailabilityRepository.findByCalendarId(availability.getCalendarId()).orElse(null);
        if (existingAvailability != null) {
            existingAvailability.setMondayAvailable(availability.isMondayAvailable());
            existingAvailability.setMondayStart(availability.getMondayStart());
            existingAvailability.setMondayEnd(availability.getMondayEnd());

            existingAvailability.setTuesdayAvailable(availability.isTuesdayAvailable());
            existingAvailability.setTuesdayStart(availability.getTuesdayStart());
            existingAvailability.setTuesdayEnd(availability.getTuesdayEnd());

            existingAvailability.setWednesdayAvailable(availability.isWednesdayAvailable());
            existingAvailability.setWednesdayStart(availability.getWednesdayStart());
            existingAvailability.setWednesdayEnd(availability.getWednesdayEnd());

            existingAvailability.setThursdayAvailable(availability.isThursdayAvailable());
            existingAvailability.setThursdayStart(availability.getThursdayStart());
            existingAvailability.setThursdayEnd(availability.getThursdayEnd());

            existingAvailability.setFridayAvailable(availability.isFridayAvailable());
            existingAvailability.setFridayStart(availability.getFridayStart());
            existingAvailability.setFridayEnd(availability.getFridayEnd());

            existingAvailability.setSaturdayAvailable(availability.isSaturdayAvailable());
            existingAvailability.setSaturdayStart(availability.getSaturdayStart());
            existingAvailability.setSaturdayEnd(availability.getSaturdayEnd());

            existingAvailability.setSundayAvailable(availability.isSundayAvailable());
            existingAvailability.setSundayStart(availability.getSundayStart());
            existingAvailability.setSundayEnd(availability.getSundayEnd());

            return userAvailabilityRepository.save(existingAvailability);
        } else {
            throw new RuntimeException("Availability not found for userId: " + availability.getCalendarId());
        }
    }

    public void resetUserAvailability(String calendarId) {
        UserAvailability availability = getAvailabilityByCalendarId(calendarId);

        if (availability == null) {
            availability = new UserAvailability();
            availability.setCalendarId(calendarId);
        }

        availability.setMondayAvailable(true);
        availability.setMondayStart("09:00");
        availability.setMondayEnd("18:00");

        availability.setTuesdayAvailable(true);
        availability.setTuesdayStart("09:00");
        availability.setTuesdayEnd("18:00");

        availability.setWednesdayAvailable(true);
        availability.setWednesdayStart("09:00");
        availability.setWednesdayEnd("18:00");

        availability.setThursdayAvailable(true);
        availability.setThursdayStart("09:00");
        availability.setThursdayEnd("18:00");

        availability.setFridayAvailable(true);
        availability.setFridayStart("09:00");
        availability.setFridayEnd("18:00");

        availability.setSaturdayAvailable(false);
        availability.setSaturdayStart("09:00");
        availability.setSaturdayEnd("18:00");

        availability.setSundayAvailable(false);
        availability.setSundayStart("09:00");
        availability.setSundayEnd("18:00");

        userAvailabilityRepository.save(availability);
    }

    public UserAvailabilityDTO convertToDTO(UserAvailability availability) {
        if (availability == null) return null;

        DayAvailabilityDTO monday = new DayAvailabilityDTO(
                availability.getMondayStart(),
                availability.getMondayEnd(),
                availability.isMondayAvailable()
        );
        DayAvailabilityDTO tuesday = new DayAvailabilityDTO(
                availability.getTuesdayStart(),
                availability.getTuesdayEnd(),
                availability.isTuesdayAvailable()
        );
        DayAvailabilityDTO wednesday = new DayAvailabilityDTO(
                availability.getWednesdayStart(),
                availability.getWednesdayEnd(),
                availability.isWednesdayAvailable()
        );
        DayAvailabilityDTO thursday = new DayAvailabilityDTO(
                availability.getThursdayStart(),
                availability.getThursdayEnd(),
                availability.isThursdayAvailable()
        );
        DayAvailabilityDTO friday = new DayAvailabilityDTO(
                availability.getFridayStart(),
                availability.getFridayEnd(),
                availability.isFridayAvailable()
        );
        DayAvailabilityDTO saturday = new DayAvailabilityDTO(
                availability.getSaturdayStart(),
                availability.getSaturdayEnd(),
                availability.isSaturdayAvailable()
        );
        DayAvailabilityDTO sunday = new DayAvailabilityDTO(
                availability.getSundayStart(),
                availability.getSundayEnd(),
                availability.isSundayAvailable()
        );

        return new UserAvailabilityDTO(
                monday, tuesday, wednesday,
                thursday, friday, saturday,
                sunday
        );
    }
}
