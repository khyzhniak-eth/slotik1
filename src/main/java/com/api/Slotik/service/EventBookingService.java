package com.api.Slotik.service;

import com.api.Slotik.dto.BookingDto;
import com.api.Slotik.dto.EventBookingRequestDTO;
import com.api.Slotik.dto.CalendarDTO;
import com.api.Slotik.dto.GoogleEventResponse;
import com.api.Slotik.model.*;
import com.api.Slotik.model.Event;
import com.api.Slotik.repository.EventBookingRepository;
import com.api.Slotik.repository.GoogleAccountsRepository;
import com.google.api.client.auth.oauth2.BearerToken;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.*;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class EventBookingService {
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();

    private final EventService eventService;
    private final GoogleAccountsRepository googleAccountsRepository;
    private final CalendarService calendarService;
    private final AuthService authService;
    private final EventBookingRepository eventBookingRepository;
    private final UserAvailabilityService userAvailabilityService;
    private final TelegramService telegramService;
    private final RestTemplate restTemplate;
    private final GoogleEventService googleEventService;

    public EventBookingService(EventService eventService,
                               GoogleAccountsRepository googleAccountsRepository,
                               CalendarService calendarService,
                               AuthService authService,
                               EventBookingRepository eventBookingRepository,
                               UserAvailabilityService userAvailabilityService,
                               TelegramService telegramService, RestTemplate restTemplate,
                               GoogleEventService googleEventService) {
        this.eventService = eventService;
        this.googleAccountsRepository = googleAccountsRepository;
        this.calendarService = calendarService;
        this.authService = authService;
        this.eventBookingRepository = eventBookingRepository;
        this.userAvailabilityService = userAvailabilityService;
        this.telegramService = telegramService;
        this.restTemplate = restTemplate;
        this.googleEventService = googleEventService;
    }


    public List<Map<String, Object>> getSortedAvailableSlots(String eventId, String accountIdBookingUser) throws Exception {
        Event event = eventService.getEventById(eventId);

        String timeZoneBookingUser = authService.getCalendarTimeZone(accountIdBookingUser);
        ZoneId bookingUserZone = ZoneId.of(timeZoneBookingUser);

        String timeZoneEventOwner = authService.getCalendarTimeZone(event.getCalendarId());
        ZoneId eventOwnerZone = ZoneId.of(timeZoneEventOwner);

        UserAvailability userAvailability = userAvailabilityService.getAvailabilityByCalendarId(event.getCalendarId());
        List<com.google.api.services.calendar.model.Event> allEvents = getAllCalendarEventsForUser(event.getTelegramId(), event);
        Duration duration = Duration.ofMinutes(event.getDurationMinutes());
        List<Map<String, Object>> result = new ArrayList<>();

        LocalDate currentDate = event.getStartDate().toLocalDate();
        LocalDate endDate = event.getEndDate().toLocalDate();

        while (!currentDate.isAfter(endDate)) {
            DayOfWeek currentDay = currentDate.getDayOfWeek();
            String startAvailableStr = null;
            String endAvailableStr = null;
            boolean isAvailable = false;

            switch (currentDay) {
                case MONDAY:
                    startAvailableStr = userAvailability.getMondayStart();
                    endAvailableStr = userAvailability.getMondayEnd();
                    isAvailable = userAvailability.isMondayAvailable();
                    break;
                case TUESDAY:
                    startAvailableStr = userAvailability.getTuesdayStart();
                    endAvailableStr = userAvailability.getTuesdayEnd();
                    isAvailable = userAvailability.isTuesdayAvailable();
                    break;
                case WEDNESDAY:
                    startAvailableStr = userAvailability.getWednesdayStart();
                    endAvailableStr = userAvailability.getWednesdayEnd();
                    isAvailable = userAvailability.isWednesdayAvailable();
                    break;
                case THURSDAY:
                    startAvailableStr = userAvailability.getThursdayStart();
                    endAvailableStr = userAvailability.getThursdayEnd();
                    isAvailable = userAvailability.isThursdayAvailable();
                    break;
                case FRIDAY:
                    startAvailableStr = userAvailability.getFridayStart();
                    endAvailableStr = userAvailability.getFridayEnd();
                    isAvailable = userAvailability.isFridayAvailable();
                    break;
                case SATURDAY:
                    startAvailableStr = userAvailability.getSaturdayStart();
                    endAvailableStr = userAvailability.getSaturdayEnd();
                    isAvailable = userAvailability.isSaturdayAvailable();
                    break;
                case SUNDAY:
                    startAvailableStr = userAvailability.getSundayStart();
                    endAvailableStr = userAvailability.getSundayEnd();
                    isAvailable = userAvailability.isSundayAvailable();
                    break;
            }

            if (!isAvailable || startAvailableStr == null || endAvailableStr == null) {
                currentDate = currentDate.plusDays(1);
                continue;
            }

            LocalTime startAvailableTime = LocalTime.parse(startAvailableStr);
            LocalTime endAvailableTime = LocalTime.parse(endAvailableStr);

            List<Map<String, String>> dailySlots = getDailyAvailableSlotsWithIntervals(
                    currentDate, startAvailableTime, endAvailableTime, duration, allEvents,
                    eventOwnerZone, bookingUserZone);

            if (!dailySlots.isEmpty()) {
                Map<String, Object> daySlots = new HashMap<>();

                ZonedDateTime dateInOwnerZone = currentDate.atStartOfDay(eventOwnerZone);
                ZonedDateTime dateInBookingZone = dateInOwnerZone.withZoneSameInstant(bookingUserZone);

                daySlots.put("date", dateInBookingZone.toLocalDate().toString());
                daySlots.put("dayOfWeek", dateInBookingZone.getDayOfWeek().toString());
                daySlots.put("slots", dailySlots);
                result.add(daySlots);
            }

            currentDate = currentDate.plusDays(1);
        }

        result.sort(Comparator.comparing(item -> LocalDate.parse((String) item.get("date"))));
        return result;
    }

    public EventBooking createBooking(EventBookingRequestDTO request) throws Exception {
        Event event = eventService.getEventById(request.getEventId());

        GoogleAccount account = googleAccountsRepository.findById(event.getCalendarId())
                .orElseThrow(() -> new RuntimeException("No Google account found for user with id: " + event.getCalendarId()));

        String accessToken = authService.getAccessTokenForAccountId(account.getId());

        List<String> guest = request.getGuestEmail();
        guest.add(request.getUserEmail());

        String eventOwnerTimeZone = authService.getCalendarTimeZone(event.getCalendarId());
        ZoneId eventOwnerZone = ZoneId.of(eventOwnerTimeZone);

        GoogleAccount bookingUserAccount = authService.getPrimaryAccount(request.getTelegramId());
        if (bookingUserAccount == null) {
            throw new RuntimeException("No primary Google account found for telegram user: " + request.getTelegramId());
        }

        String bookingUserTimeZone = authService.getCalendarTimeZone(bookingUserAccount.getId());
        ZoneId bookingUserZone = ZoneId.of(bookingUserTimeZone);

        LocalDateTime startDateTimeInBookingZone = parseLocalDateTime(request.getStartDateTime());
        LocalDateTime endDateTimeInBookingZone = parseLocalDateTime(request.getEndDateTime());

        ZonedDateTime startInBookingZone = startDateTimeInBookingZone.atZone(bookingUserZone);
        ZonedDateTime endInBookingZone = endDateTimeInBookingZone.atZone(bookingUserZone);

        ZonedDateTime startInOwnerZone = startInBookingZone.withZoneSameInstant(eventOwnerZone);
        ZonedDateTime endInOwnerZone = endInBookingZone.withZoneSameInstant(eventOwnerZone);

        LocalDateTime startDateTimeForOwner = startInOwnerZone.toLocalDateTime();
        LocalDateTime endDateTimeForOwner = endInOwnerZone.toLocalDateTime();

        GoogleEventResponse googleEventResponse = googleEventService.createGoogleMeetEvent(
                accessToken,
                account.getEmail(),
                event,
                request,
                eventOwnerTimeZone,
                startDateTimeForOwner,
                endDateTimeForOwner
        );

        EventBooking eventBooking = new EventBooking();
        eventBooking.setEventId(request.getEventId());
        eventBooking.setEventName(event.getName());
        eventBooking.setDurationMinutes(event.getDurationMinutes());
        eventBooking.setPrice(event.getPrice());
        eventBooking.setTelegramId(request.getTelegramId());
        eventBooking.setUserEmail(request.getUserEmail());
        eventBooking.setGuestEmail(request.getGuestEmail().toString());
        eventBooking.setSummary(request.getSummary());

        eventBooking.setStartDateTime(startDateTimeForOwner);
        eventBooking.setEndDateTime(endDateTimeForOwner);
        eventBooking.setTimeZone(eventOwnerTimeZone);

        eventBooking.setComment(request.getComment());
        eventBooking.setGoogleEventId(googleEventResponse.getEventId());
        eventBooking.setGoogleMeetLink(googleEventResponse.getMeetLink());

        telegramService.sendBookingConfirmation(
                String.valueOf(eventBooking.getTelegramId()),
                eventBooking.getSummary(),
                formatLocalDateTime(startDateTimeInBookingZone),
                eventBooking.getGoogleMeetLink(),
                toPrettyString(request.getGuestEmail()),
                eventBooking.getComment()
        );

        telegramService.sendMeetingInvitation(
                String.valueOf(event.getTelegramId()),
                eventBooking.getSummary(),
                formatLocalDateTime(startDateTimeForOwner),
                eventBooking.getGoogleMeetLink(),
                toPrettyString(request.getGuestEmail()),
                event.getPrice(),
                eventBooking.getComment()
        );

        return eventBookingRepository.save(eventBooking);
    }

    public EventBooking getBookingById(String bookingId) {
        return eventBookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found for id: " + bookingId));
    }

    public EventBooking updateBooking(String bookingId, EventBookingRequestDTO request) throws Exception {
        EventBooking existingBooking = getBookingById(bookingId);

        Event event = eventService.getEventById(existingBooking.getEventId());

        GoogleAccount account = googleAccountsRepository.findById(event.getCalendarId())
                .orElseThrow(() -> new RuntimeException("No Google account found for user with id: " + event.getCalendarId()));

        String accessToken = authService.getAccessTokenForAccountId(account.getId());

        String eventOwnerTimeZone = authService.getCalendarTimeZone(event.getCalendarId());
        ZoneId eventOwnerZone = ZoneId.of(eventOwnerTimeZone);

        GoogleAccount bookingUserAccount = authService.getPrimaryAccount(request.getTelegramId());
        if (bookingUserAccount == null) {
            throw new RuntimeException("No primary Google account found for telegram user: " + request.getTelegramId());
        }

        String bookingUserTimeZone = authService.getCalendarTimeZone(bookingUserAccount.getId());
        ZoneId bookingUserZone = ZoneId.of(bookingUserTimeZone);

        LocalDateTime startDateTimeInBookingZone = parseLocalDateTime(request.getStartDateTime());
        LocalDateTime endDateTimeInBookingZone = parseLocalDateTime(request.getEndDateTime());

        System.out.println("=== DEBUG UPDATE BOOKING ===");
        System.out.println("Booking ID: " + bookingId);
        System.out.println("Old startDateTime: " + existingBooking.getStartDateTime());
        System.out.println("New startDateTime (booking zone): " + startDateTimeInBookingZone);

        ZonedDateTime startInBookingZone = startDateTimeInBookingZone.atZone(bookingUserZone);
        ZonedDateTime endInBookingZone = endDateTimeInBookingZone.atZone(bookingUserZone);

        ZonedDateTime startInOwnerZone = startInBookingZone.withZoneSameInstant(eventOwnerZone);
        ZonedDateTime endInOwnerZone = endInBookingZone.withZoneSameInstant(eventOwnerZone);

        LocalDateTime startDateTimeForOwner = startInOwnerZone.toLocalDateTime();
        LocalDateTime endDateTimeForOwner = endInOwnerZone.toLocalDateTime();

        System.out.println("New startDateTime (owner zone): " + startDateTimeForOwner);
        System.out.println("=== END DEBUG ===");

        googleEventService.updateGoogleMeetEvent(
                accessToken,
                account.getEmail(),
                existingBooking.getGoogleEventId(),
                request,
                eventOwnerTimeZone,
                startDateTimeForOwner,
                endDateTimeForOwner
        );

        existingBooking.setSummary(request.getSummary());
        existingBooking.setComment(request.getComment());
        existingBooking.setStartDateTime(startDateTimeForOwner);
        existingBooking.setEndDateTime(endDateTimeForOwner);
        existingBooking.setTimeZone(eventOwnerTimeZone);

        if (request.getGuestEmail() != null) {
            existingBooking.setGuestEmail(request.getGuestEmail().toString());
        }

        telegramService.sendBookingUpdateNotification(
                String.valueOf(existingBooking.getTelegramId()),
                existingBooking.getSummary(),
                formatLocalDateTime(startDateTimeInBookingZone),
                existingBooking.getGoogleMeetLink(),
                existingBooking.getComment()
        );

        telegramService.sendMeetingUpdateNotification(
                String.valueOf(event.getTelegramId()),
                existingBooking.getSummary(),
                formatLocalDateTime(startDateTimeForOwner),
                existingBooking.getGoogleMeetLink(),
                event.getPrice(),
                existingBooking.getComment()
        );

        return eventBookingRepository.save(existingBooking);
    }

    public List<BookingDto> getAllEventsFromAllCalendarsAsBooking(Long telegramId) {
        List<BookingDto> allBookings = new ArrayList<>();

        try {
            GoogleAccount userAccount = authService.getPrimaryAccount(telegramId);
            String userTimeZone = userAccount != null ? authService.getCalendarTimeZone(userAccount.getId()) : "UTC";

            List<EventBooking> myBookings = getAllBookings(telegramId);

            List<EventBooking> eventBookings = getEventBookingsWhereUserIsOwner(telegramId);

            for (EventBooking eventBooking : myBookings) {
                BookingDto dto = convertBookingToDtoOptimized(eventBooking, telegramId, userTimeZone);
                allBookings.add(dto);
            }

            for (EventBooking eventBooking : eventBookings) {
                BookingDto dto = convertBookingToDtoOptimized(eventBooking, telegramId, userTimeZone);
                allBookings.add(dto);
            }

            List<BookingDto> calendarBookings = getCalendarEventsAsBookingDto(telegramId, userTimeZone);

            Set<String> dbEventIds = Stream.concat(myBookings.stream(), eventBookings.stream())
                    .map(EventBooking::getGoogleEventId)
                    .filter(id -> id != null && !id.isEmpty())
                    .collect(Collectors.toSet());

            for (BookingDto calendarBooking : calendarBookings) {
                if (!dbEventIds.contains(calendarBooking.getGoogleEventId())) {
                    allBookings.add(calendarBooking);
                }
            }

            allBookings.sort((b1, b2) -> {
                if (b1.getStartDateTime() == null) return 1;
                if (b2.getStartDateTime() == null) return -1;
                return b1.getStartDateTime().compareTo(b2.getStartDateTime());
            });

            Map<String, BookingDto> uniqueBookings = new LinkedHashMap<>();

            for (BookingDto booking : allBookings) {
                String uniqueKey;

                if (booking.getId() != null && !booking.getId().isEmpty() && !booking.getType().equals("google-booking")) {
                    uniqueKey = "db_" + booking.getId();
                }
                else if (booking.getGoogleEventId() != null && !booking.getGoogleEventId().isEmpty()) {
                    uniqueKey = "google_" + booking.getGoogleEventId();
                }
                else {
                    uniqueKey = "unique_" + booking.getStartDateTime() + "_" + booking.getSummary();
                }

                if (!uniqueBookings.containsKey(uniqueKey)) {
                    uniqueBookings.put(uniqueKey, booking);
                } else {
                    BookingDto existing = uniqueBookings.get(uniqueKey);
                    if (existing.getType().equals("google-booking") && !booking.getType().equals("google-booking")) {
                        uniqueBookings.put(uniqueKey, booking);
                    }
                }
            }

            List<BookingDto> finalBookings = new ArrayList<>(uniqueBookings.values());
            finalBookings.sort((b1, b2) -> {
                if (b1.getStartDateTime() == null) return 1;
                if (b2.getStartDateTime() == null) return -1;
                return b1.getStartDateTime().compareTo(b2.getStartDateTime());
            });

            return finalBookings;

        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public List<EventBooking> getAllBookings(Long telegramId) {
        return eventBookingRepository.findByTelegramId(telegramId);
    }


    private List<EventBooking> getEventBookingsWhereUserIsOwner(Long telegramId) {
        List<Event> userEvents = eventService.getAllEventsForTelegramId(telegramId);
        List<EventBooking> eventBookings = new ArrayList<>();

        for (Event event : userEvents) {
            List<EventBooking> bookingsForEvent = eventBookingRepository.findByEventId(event.getId());
            eventBookings.addAll(bookingsForEvent);
        }

        return eventBookings;
    }

    private String formatLocalDateTime(LocalDateTime dateTime) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy, HH:mm", new Locale("en"));
        return dateTime.format(formatter);
    }

    private List<Map<String, String>> getDailyAvailableSlotsWithIntervals(LocalDate date, LocalTime startAvailableTime,
                                                                          LocalTime endAvailableTime, Duration duration,
                                                                          List<com.google.api.services.calendar.model.Event> googleEvents,
                                                                          ZoneId ownerZone, ZoneId bookingUserZone) {
        List<Map<String, String>> slots = new ArrayList<>();
        LocalTime currentSlot = startAvailableTime;

        ZonedDateTime nowInOwnerZone = ZonedDateTime.now(ownerZone);

        while (!currentSlot.plus(duration).isAfter(endAvailableTime)) {
            LocalDateTime slotStartInOwnerZone = LocalDateTime.of(date, currentSlot);
            LocalDateTime slotEndInOwnerZone = slotStartInOwnerZone.plus(duration);

            ZonedDateTime slotStartZoned = slotStartInOwnerZone.atZone(ownerZone);
            ZonedDateTime slotEndZoned = slotEndInOwnerZone.atZone(ownerZone);

            if (!slotStartZoned.isAfter(nowInOwnerZone)) {
                currentSlot = currentSlot.plusMinutes(30);
                continue;
            }

            boolean isAvailable = googleEvents.stream().noneMatch(event -> {
                try {
                    if (event.getStart() == null || event.getEnd() == null) {
                        return false;
                    }

                    if (event.getStart().getDateTime() == null || event.getEnd().getDateTime() == null) {
                        if (event.getStart().getDate() != null && event.getEnd().getDate() != null) {
                            LocalDate eventStartDate = LocalDate.parse(event.getStart().getDate().toStringRfc3339().substring(0, 10));
                            LocalDate eventEndDate = LocalDate.parse(event.getEnd().getDate().toStringRfc3339().substring(0, 10));
                            return !date.isBefore(eventStartDate) && date.isBefore(eventEndDate);
                        }
                        return false;
                    }

                    ZonedDateTime eventStart = ZonedDateTime.parse(event.getStart().getDateTime().toStringRfc3339());
                    ZonedDateTime eventEnd = ZonedDateTime.parse(event.getEnd().getDateTime().toStringRfc3339());

                    return (slotStartZoned.toInstant().isBefore(eventEnd.toInstant()) &&
                            slotEndZoned.toInstant().isAfter(eventStart.toInstant()));

                } catch (Exception e) {
                    System.err.println("Ошибка обработки события: " + e.getMessage());
                    return false;
                }
            });

            if (isAvailable) {
                ZonedDateTime slotStartInBookingZone = slotStartZoned.withZoneSameInstant(bookingUserZone);
                ZonedDateTime slotEndInBookingZone = slotEndZoned.withZoneSameInstant(bookingUserZone);

                Map<String, String> slot = new HashMap<>();
                slot.put("startDate", slotStartInBookingZone.toLocalDateTime().toString());
                slot.put("endDate", slotEndInBookingZone.toLocalDateTime().toString());
                slot.put("timezone", bookingUserZone.getId());
                slots.add(slot);
            }

            currentSlot = currentSlot.plusMinutes(30);
        }

        return slots;
    }

    private Calendar getCalendarService(String accessToken) throws GeneralSecurityException, IOException {
        Credential credential = new Credential(BearerToken.authorizationHeaderAccessMethod())
                .setAccessToken(accessToken);

        return new Calendar.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                JSON_FACTORY,
                credential
                ).build();
    }

    private BookingDto convertBookingToDtoOptimized(EventBooking eventBooking, Long telegramId, String userTimeZone) {
        BookingDto dto = new BookingDto();

        dto.setId(eventBooking.getId());
        dto.setEventId(eventBooking.getEventId());
        dto.setEventName(eventBooking.getEventName());
        dto.setPrice(eventBooking.getPrice());
        dto.setDurationMinutes(eventBooking.getDurationMinutes());
        dto.setTelegramId(eventBooking.getTelegramId());
        dto.setUserEmail(eventBooking.getUserEmail());
        dto.setSummary(eventBooking.getSummary());
        dto.setGuestEmail(eventBooking.getGuestEmail());
        dto.setGoogleMeetLink(eventBooking.getGoogleMeetLink());
        dto.setComment(eventBooking.getComment());
        dto.setGoogleEventId(eventBooking.getGoogleEventId());

        try {
            Event event = eventService.getEventById(eventBooking.getEventId());

            String savedTimeZone = eventBooking.getTimeZone() != null ? eventBooking.getTimeZone() : "UTC";

            ZonedDateTime startSaved = eventBooking.getStartDateTime().atZone(ZoneId.of(savedTimeZone));
            ZonedDateTime endSaved = eventBooking.getEndDateTime().atZone(ZoneId.of(savedTimeZone));

            ZonedDateTime startInUserZone = startSaved.withZoneSameInstant(ZoneId.of(userTimeZone));
            ZonedDateTime endInUserZone = endSaved.withZoneSameInstant(ZoneId.of(userTimeZone));

            dto.setStartDateTime(startInUserZone.toLocalDateTime());
            dto.setEndDateTime(endInUserZone.toLocalDateTime());

            if (event.getTelegramId().equals(telegramId) && !eventBooking.getTelegramId().equals(telegramId)) {
                dto.setType("event-booking");
            } else {
                dto.setType("my-booking");
            }
        } catch (Exception e) {
            dto.setStartDateTime(eventBooking.getStartDateTime());
            dto.setEndDateTime(eventBooking.getEndDateTime());
            dto.setType("event-booking");
            System.err.println("Error converting booking to DTO: " + e.getMessage());
        }

        return dto;
    }

    private List<com.google.api.services.calendar.model.Event> getAllCalendarEventsForUser(Long telegramId, Event event) {
        List<com.google.api.services.calendar.model.Event> allEvents = new ArrayList<>();

        try {
            DateTime startDateTime = new DateTime(Date.from(event.getStartDate()
                    .atZone(ZoneId.of("UTC")).toInstant()));

            DateTime endDateTime = new DateTime(Date.from(event.getEndDate()
                    .atZone(ZoneId.of("UTC")).toInstant()));

            List<CalendarDTO> calendars = calendarService.getAllUserCalendarsFromTelegramId(telegramId);

            for (CalendarDTO calendar : calendars) {
                try {
                    GoogleAccount account = authService.getAllUsersForTelegramId(telegramId)
                            .stream()
                            .filter(acc -> acc.getEmail().equals(calendar.getPrimaryEmail()))
                            .findFirst()
                            .orElse(null);

                    if (account == null) {
                        System.err.println("GoogleAccount не знайдено д��я email: " + calendar.getPrimaryEmail());
                        continue;
                    }

                    String accessToken = authService.getAccessTokenForAccountId(account.getId());
                    if (accessToken == null || accessToken.isEmpty()) {
                        System.err.println("Access token відсутній для календаря: " + calendar.getIdCalendar());
                        continue;
                    }

                    Calendar service = getCalendarService(accessToken);

                    Events events = service.events().list(calendar.getPrimaryEmail())
                            .setTimeMin(startDateTime)
                            .setTimeMax(endDateTime)
                            .setOrderBy("startTime")
                            .setSingleEvents(true)
                            .execute();

                    if (events.getItems() != null) {
                        allEvents.addAll(events.getItems());
                        System.out.println("Получено " + events.getItems().size() +
                                " подій з календаря: " + calendar.getSummary());
                    }

                } catch (Exception e) {
                    System.err.println("Ошибка получения событий из календаря " +
                            calendar.getSummary() + ": " + e.getMessage());
                }
            }

            System.out.println("Всего получено " + allEvents.size() + " событий из всех календарей");

        } catch (Exception e) {
            System.err.println("Ошибка получения событий для пользователя " + telegramId + ": " + e.getMessage());
        }

        return allEvents;
    }

    private String toPrettyString(List<String> list) {
        if (list == null || list.isEmpty()) return "";
        if (list.size() == 1) return list.get(0);
        if (list.size() == 2) return list.get(0) + " і " + list.get(1);

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < list.size() - 1; i++) {
            builder.append(list.get(i)).append(", ");
        }
        builder.append("і ").append(list.get(list.size() - 1));
        return builder.toString();
    }

    private List<BookingDto> getCalendarEventsAsBookingDto(Long telegramId, String userTimeZone) {
        List<BookingDto> allBookings = new ArrayList<>();
        List<CalendarDTO> calendars = calendarService.getAllUserCalendarsFromTelegramId(telegramId);

        System.out.println("Загрузка подій з " + calendars.size() + " календарів...");

        for (CalendarDTO calendar : calendars) {
            try {
                long calendarStartTime = System.currentTimeMillis();

                GoogleAccount account = authService.getAllUsersForTelegramId(telegramId)
                        .stream()
                        .filter(acc -> acc.getEmail().equals(calendar.getPrimaryEmail()))
                        .findFirst()
                        .orElse(null);

                if (account == null) {
                    System.err.println("GoogleAccount не знайдено для email: " + calendar.getPrimaryEmail());
                    continue;
                }

                String accessToken = authService.getAccessTokenForAccountId(account.getId());

                if (accessToken == null || accessToken.isEmpty()) {
                    System.err.println("Access token відсутній для календаря: " + calendar.getIdCalendar());
                    continue;
                }

                HttpHeaders headers = new HttpHeaders();
                headers.setBearerAuth(accessToken);
                HttpEntity<String> entity = new HttpEntity<>(headers);

                String now = ZonedDateTime.now(ZoneId.of(userTimeZone)).toInstant().toString();
                String url = "https://www.googleapis.com/calendar/v3/calendars/" + calendar.getPrimaryEmail() + "/events" +
                        "?timeMin=" + now +
                        "&singleEvents=true" +
                        "&orderBy=startTime" +
                        "&maxResults=50";

                Map<String, Object> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class).getBody();

                if (response != null) {
                    List<Map<String, Object>> events = (List<Map<String, Object>>) response.get("items");

                    if (events != null && !events.isEmpty()) {
                        for (Map<String, Object> event : events) {
                            BookingDto bookingDto = mapGoogleEventToBookingDtoOptimized(event, calendar, telegramId, userTimeZone);
                            if (bookingDto != null) {
                                allBookings.add(bookingDto);
                            }
                        }

                        long calendarTime = System.currentTimeMillis() - calendarStartTime;
                        System.out.println("Календарь '" + calendar.getSummary() + "': " + events.size() + " подій за " + calendarTime + "ms");
                    }
                }

                } catch (Exception e) {
                System.err.println("Помилка отримання подій з календаря " + calendar.getSummary() + ": " + e.getMessage());
            }
        }

        System.out.println("Всього Google подій: " + allBookings.size());
        return allBookings;
    }

    private BookingDto mapGoogleEventToBookingDtoOptimized(Map<String, Object> googleEvent, CalendarDTO calendar, Long telegramId, String userTimeZone) {
        try {
            BookingDto dto = new BookingDto();

            dto.setId((String) googleEvent.get("id"));
            dto.setSummary((String) googleEvent.getOrDefault("summary", "Без назви"));
            dto.setComment((String) googleEvent.getOrDefault("description", ""));
            dto.setGoogleEventId((String) googleEvent.get("id"));
            dto.setTelegramId(telegramId);

            Map<String, Object> start = (Map<String, Object>) googleEvent.get("start");
            Map<String, Object> end = (Map<String, Object>) googleEvent.get("end");

            if (start != null && end != null) {

                LocalDateTime startTime = parseGoogleDateTimeToUserZone(start, userTimeZone);
                LocalDateTime endTime = parseGoogleDateTimeToUserZone(end, userTimeZone);

                dto.setStartDateTime(startTime);
                dto.setEndDateTime(endTime);

                if (startTime != null && endTime != null) {
                    long minutes = java.time.Duration.between(startTime, endTime).toMinutes();
                    dto.setDurationMinutes((int) minutes);
                }
            }

            String meetLink = (String) googleEvent.get("hangoutLink");
            String htmlLink = (String) googleEvent.get("htmlLink");

            if (meetLink != null && !meetLink.isEmpty()) {
                dto.setGoogleMeetLink(meetLink);
            } else {
                dto.setGoogleMeetLink(htmlLink);
            }

            List<Map<String, Object>> attendees = (List<Map<String, Object>>) googleEvent.get("attendees");
            if (attendees != null && !attendees.isEmpty()) {
                List<String> emails = attendees.stream()
                        .map(attendee -> (String) attendee.get("email"))
                        .filter(email -> email != null && !email.isEmpty())
                        .collect(Collectors.toList());

                if (!emails.isEmpty()) {
                    dto.setUserEmail(emails.get(0));
                    if (emails.size() > 1) {
                        dto.setGuestEmail(String.join(", ", emails.subList(1, emails.size())));
                    }
                }
            }

            if (dto.getUserEmail() == null || dto.getUserEmail().isEmpty()) {
                dto.setUserEmail(calendar.getPrimaryEmail());
            }

            dto.setPrice(0.0);
            dto.setEventId(null);
            dto.setEventName(calendar.getSummary());

            if (dto.getComment() == null || dto.getComment().isEmpty()) {
                dto.setComment("No comment.");
            }

            dto.setType("google-booking");

            return dto;

        } catch (Exception e) {
            System.err.println("Помилка мапингу події в BookingDto: " + e.getMessage());
            return null;
        }
    }

    private LocalDateTime parseGoogleDateTimeToUserZone(Map<String, Object> dateTimeMap, String userTimeZone) {
        try {
            String dateTimeStr = (String) dateTimeMap.get("dateTime");
            if (dateTimeStr != null) {
                ZonedDateTime zonedDateTime = ZonedDateTime.parse(dateTimeStr);
                ZonedDateTime userZonedDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of(userTimeZone));
                return userZonedDateTime.toLocalDateTime();
            }

            String dateStr = (String) dateTimeMap.get("date");
            if (dateStr != null) {
                return LocalDateTime.parse(dateStr + "T00:00:00");
            }

            return null;

        } catch (Exception e) {
            System.err.println("Помилка парсингу дати: " + e.getMessage());
            return LocalDateTime.now();
        }
    }

    private LocalDateTime parseLocalDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isEmpty()) {
            throw new IllegalArgumentException("DateTime string cannot be null or empty");
        }

        try {
            String normalizedDateTime = dateTimeStr;

            if (normalizedDateTime.matches(".*T\\d{2}:\\d{2}$")) {
                normalizedDateTime += ":00";
            }

            if (normalizedDateTime.endsWith("Z")) {
                return OffsetDateTime.parse(normalizedDateTime).toLocalDateTime();
            } else if (normalizedDateTime.matches(".*[+-]\\d{2}:\\d{2}$")) {
                return OffsetDateTime.parse(normalizedDateTime).toLocalDateTime();
            } else {
                return LocalDateTime.parse(normalizedDateTime);
            }

        } catch (Exception e) {
            System.err.println("Ошибка парсинга LocalDateTime: " + dateTimeStr + ", error: " + e.getMessage());
            throw new IllegalArgumentException("Cannot parse DateTime: " + dateTimeStr, e);
        }
    }
}
