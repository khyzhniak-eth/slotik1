package com.api.Slotik.service;

import com.api.Slotik.dto.EventBookingRequestDTO;
import com.api.Slotik.dto.GoogleEventResponse;
import com.api.Slotik.model.Event;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GoogleEventService {

    private final RestTemplate restTemplate = new RestTemplate();

    public GoogleEventResponse createGoogleMeetEvent(
            String accessToken,
            String accountEmail,
            Event event,
            EventBookingRequestDTO request,
            String timeZone,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime) {
        Map<String, Object> eventData = new HashMap<>();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            eventData.put("summary", request.getSummary());
            eventData.put("description", request.getComment());

            DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
            String formattedStartDateTime = startDateTime.format(formatter);
            String formattedEndDateTime = endDateTime.format(formatter);

            Map<String, Object> start = new HashMap<>();
            start.put("dateTime", formattedStartDateTime);
            start.put("timeZone", timeZone);
            eventData.put("start", start);

            Map<String, Object> end = new HashMap<>();
            end.put("dateTime", formattedEndDateTime);
            end.put("timeZone", timeZone);
            eventData.put("end", end);

            if (request.getGuestEmail() != null && !request.getGuestEmail().isEmpty()) {
                List<Map<String, Object>> attendees = request.getGuestEmail().stream()
                    .filter(email -> email != null && !email.isEmpty())
                    .map(email -> {
                        Map<String, Object> attendee = new HashMap<>();
                        attendee.put("email", email);
                        return attendee;
                    })
                    .toList();

                if (!attendees.isEmpty()) {
                    eventData.put("attendees", attendees);
                }
            }

            Map<String, Object> conferenceData = new HashMap<>();
            Map<String, Object> createRequest = new HashMap<>();
            createRequest.put("requestId", event.getId() + "_" + System.currentTimeMillis());
            createRequest.put("conferenceSolutionKey", Map.of("type", "hangoutsMeet"));
            conferenceData.put("createRequest", createRequest);
            eventData.put("conferenceData", conferenceData);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(eventData, headers);

            String url = "https://www.googleapis.com/calendar/v3/calendars/" + accountEmail + "/events?conferenceDataVersion=1";

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(url, entity, Map.class);

            String eventId = response != null ? (String) response.get("id") : null;

            String meetLink = null;

            if (response != null && response.containsKey("hangoutLink")) {
                meetLink = (String) response.get("hangoutLink");
            }

            if (meetLink == null && response != null && response.containsKey("conferenceData")) {
                Object conferenceDataObj = response.get("conferenceData");
                if (conferenceDataObj instanceof Map<?, ?>) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> responseConferenceData = (Map<String, Object>) conferenceDataObj;
                    if (responseConferenceData.containsKey("entryPoints")) {
                        Object entryPointsObj = responseConferenceData.get("entryPoints");
                        if (entryPointsObj instanceof List<?>) {
                            @SuppressWarnings("unchecked")
                            List<Object> entryPoints = (List<Object>) entryPointsObj;
                            for (Object entryPointObj : entryPoints) {
                                if (entryPointObj instanceof Map<?, ?>) {
                                    @SuppressWarnings("unchecked")
                                    Map<String, Object> entryPoint = (Map<String, Object>) entryPointObj;
                                    if ("video".equals(entryPoint.get("entryPointType"))) {
                                        meetLink = (String) entryPoint.get("uri");
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            return new GoogleEventResponse(eventId, meetLink);

        } catch (HttpClientErrorException e) {
            System.err.println("Google Calendar API Error: " + e.getStatusCode());
            System.err.println("Response body: " + e.getResponseBodyAsString());
            System.err.println("Request data: " + eventData);
            throw new RuntimeException("Failed to create Google Meet event: " + e.getMessage() +
                ". Response: " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            System.err.println("Request data: " + eventData);
            throw new RuntimeException("Failed to create Google Meet event: " + e.getMessage(), e);
        }
    }

    public void updateGoogleMeetEvent(
            String accessToken,
            String accountEmail,
            String eventId,
            EventBookingRequestDTO request,
            String timeZone,
            LocalDateTime startDateTime,
            LocalDateTime endDateTime) {
        Map<String, Object> eventData = new HashMap<>();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);

            eventData.put("summary", request.getSummary());
            eventData.put("description", request.getComment());

            DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
            String formattedStartDateTime = startDateTime.format(formatter);
            String formattedEndDateTime = endDateTime.format(formatter);

            Map<String, Object> start = new HashMap<>();
            start.put("dateTime", formattedStartDateTime);
            start.put("timeZone", timeZone);
            eventData.put("start", start);

            Map<String, Object> end = new HashMap<>();
            end.put("dateTime", formattedEndDateTime);
            end.put("timeZone", timeZone);
            eventData.put("end", end);

            if (request.getGuestEmail() != null && !request.getGuestEmail().isEmpty()) {
                List<Map<String, Object>> attendees = request.getGuestEmail().stream()
                    .filter(email -> email != null && !email.isEmpty())
                    .map(email -> {
                        Map<String, Object> attendee = new HashMap<>();
                        attendee.put("email", email);
                        return attendee;
                    })
                    .toList();

                if (!attendees.isEmpty()) {
                    eventData.put("attendees", attendees);
                }
            }

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(eventData, headers);

            String url = "https://www.googleapis.com/calendar/v3/calendars/" + accountEmail + "/events/" + eventId;

            restTemplate.put(url, entity);

            System.out.println("Google Calendar event updated successfully: " + eventId);

        } catch (HttpClientErrorException e) {
            System.err.println("Google Calendar API Error: " + e.getStatusCode());
            System.err.println("Response body: " + e.getResponseBodyAsString());
            System.err.println("Request data: " + eventData);
            throw new RuntimeException("Failed to update Google Meet event: " + e.getMessage() +
                ". Response: " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            System.err.println("Request data: " + eventData);
            throw new RuntimeException("Failed to update Google Meet event: " + e.getMessage(), e);
        }
    }
}
