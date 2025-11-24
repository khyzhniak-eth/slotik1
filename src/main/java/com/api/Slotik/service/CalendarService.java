package com.api.Slotik.service;

import com.api.Slotik.dto.CalendarDTO;
import com.api.Slotik.model.GoogleAccount;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class CalendarService {

    private final RestTemplate restTemplate;
    private final AuthService authService;

    public CalendarService(AuthService authService) {
        this.authService = authService;
        this.restTemplate = new RestTemplate();
    }

    public List<CalendarDTO> getAllUserCalendarsFromTelegramId(Long telegramId) {
        List<CalendarDTO> primaryCalendars = new ArrayList<>();
        List<CalendarDTO> otherCalendars = new ArrayList<>();

        for (GoogleAccount account : authService.getAllUsersForTelegramId(telegramId)) {
            String accessToken = authService.getAccessTokenForAccountId(account.getId());

            if (accessToken == null || accessToken.isEmpty()) {
                System.err.println("Access token is missing for user with telegramId: " + telegramId);
                continue;
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);

            HttpEntity<String> entity = new HttpEntity<>(headers);

            String url = "https://www.googleapis.com/calendar/v3/users/me/calendarList";

            try {
                Map<String, Object> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class).getBody();
                List<Map<String, Object>> items = (List<Map<String, Object>>) response.get("items");

                if (items != null) {
                    items.stream()
                            .filter(calendar -> "owner".equals(calendar.get("accessRole")))
                            .forEach(calendar -> {
                                CalendarDTO calendarDTO = new CalendarDTO();
                                if (Boolean.TRUE.equals(calendar.get("primary"))) {
                                    calendarDTO.setSummary("Основний");
                                    primaryCalendars.add(calendarDTO);
                                } else {
                                    calendarDTO.setSummary(calendar.getOrDefault("summary", "Unnamed Calendar").toString());
                                    otherCalendars.add(calendarDTO);
                                }
                                calendarDTO.setIdCalendar(calendar.get("id").toString());
                                calendarDTO.setPrimaryEmail(account.getEmail());
                            });
                }
            } catch (Exception e) {
                System.err.println("Failed to fetch calendars for telegramId: " + telegramId + ". Error: " + e.getMessage());
            }
        }

        primaryCalendars.addAll(otherCalendars);
        return primaryCalendars;
    }

    public CalendarDTO getCalendarById(Long telegramId, String calendarId) {
        List<CalendarDTO> allCalendars = getAllUserCalendarsFromTelegramId(telegramId);

        return allCalendars.stream()
                .filter(calendar -> calendarId.equals(calendar.getIdCalendar()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Calendar with ID: " + calendarId + " not found for Telegram ID: " + telegramId));
    }
}

