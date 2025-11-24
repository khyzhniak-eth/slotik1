package com.api.Slotik.service;

import com.api.Slotik.dto.TelegramMessageDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class TelegramService {

    @Value("${bot.token}")
    private String BOT_TOKEN;

    public void sendMessage(TelegramMessageDTO messageDTO) {
        try {
            String urlString = "https://api.telegram.org/bot" + BOT_TOKEN + "/sendMessage";
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; utf-8");
            conn.setRequestProperty("Accept", "application/json");

            ObjectMapper mapper = new ObjectMapper();

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("chat_id", messageDTO.getChat_id());
            payload.put("text", messageDTO.getText());
            payload.put("parse_mode", "HTML");

            String jsonPayload = mapper.writeValueAsString(payload);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonPayload.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            System.out.println("Response Code: " + responseCode);

            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }
                System.out.println("Response: " + response.toString());
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void sendBookingConfirmation(String chatId,
                                        String meetingName, String dateTime,
                                        String meetingLink, String guestInfo,
                                        String optionalDescription) {
        StringBuilder message = new StringBuilder("✅ Booking Confirmed!\n\n" +
                "Your call has been successfully booked. Here are the details:\n");

        if (meetingName != null && !meetingName.isBlank()) {
            message.append("Meeting Name: ").append(meetingName).append("\n");
        }

        if (dateTime != null && !dateTime.isBlank()) {
            message.append("Date & Time: ").append(dateTime).append("\n");
        }

        if (meetingLink != null && !meetingLink.isBlank()) {
            message.append("Join Link: <a href=\"")
                    .append(meetingLink)
                    .append("\">Join Google Meet</a>\n");
        }

        if (guestInfo != null && !guestInfo.isBlank()) {
            message.append("Participants: ").append(guestInfo).append("\n");
        }

        if (optionalDescription != null && !optionalDescription.isBlank()) {
            message.append("Details: ").append(optionalDescription).append("\n");
        }

        message.append("\n📢 Reminder notifications will be sent 10 minutes before the call.\n\n")
                .append("Powered by: Slotik");

        TelegramMessageDTO dto = new TelegramMessageDTO(chatId, message.toString());
        sendMessage(dto);
    }

    public void sendMeetingInvitation(String chatId,
                                      String meetingName, String dateTime,
                                      String meetingLink, String guestInfo,
                                      double paymentAmount, String optionalDescription) {
        StringBuilder message = new StringBuilder();
        message.append("📞 New meeting created!\n")
                .append("Someone has scheduled a meeting with you. Meeting details:\n\n");

        if (meetingName != null && !meetingName.isBlank()) {
            message.append("Meeting Name: ").append(meetingName).append("\n");
        }
        if (dateTime != null && !dateTime.isBlank()) {
            message.append("Date & Time: ").append(dateTime).append("\n");
        }
        if (meetingLink != null && !meetingLink.isBlank()) {
            message.append("Join Link: <a href=\"").append(meetingLink).append("\">Join Google Meet</a>\n");
        }
        if (guestInfo != null && !guestInfo.isBlank()) {
            message.append("Participants: ").append(guestInfo).append("\n");
        }
        if (paymentAmount > 0) {
            message.append("Price: ").append(paymentAmount).append("$ (Payment confirmed)\n");
        }
        if (optionalDescription != null && !optionalDescription.isBlank()) {
            message.append("Details: ").append(optionalDescription).append("\n");
        }

        message.append("\nPowered by: Slotik");

        TelegramMessageDTO dto = new TelegramMessageDTO(chatId, message.toString());
        sendMessage(dto);
    }

    public void sendEventCancellation(String chatId,
                                      String meetingName, String dateTime,
                                      String guestInfo) {
        StringBuilder message = new StringBuilder();
        message.append("❌ Event Canceled!\n\n");

        if (meetingName != null && !meetingName.isBlank()) {
            message.append("Meeting Name: ").append(meetingName).append("\n");
        }
        if (dateTime != null && !dateTime.isBlank()) {
            message.append("Date & Time: ").append(dateTime).append("\n");
        }
        if (guestInfo != null && !guestInfo.isBlank()) {
            message.append("Participants: ").append(guestInfo).append("\n");
        }

        message.append("\nPowered by: Slotik");

        TelegramMessageDTO dto = new TelegramMessageDTO(chatId, message.toString());
        sendMessage(dto);
    }

    public void sendMeetingUpdate(String chatId,
                                  String meetingName, String updatedDateTime,
                                  String updatedMeetingLink, String updatedGuestInfo) {
        StringBuilder message = new StringBuilder();
        message.append("⚠️ Meeting Updated!\n");

        if (meetingName != null && !meetingName.isBlank()) {
            message.append("Details for the meeting [").append(meetingName).append("] have been updated.\n");
        }

        message.append("Please review the new details below:\n\n");

        if (updatedDateTime != null && !updatedDateTime.isBlank()) {
            message.append("New Date & Time: ").append(updatedDateTime).append("\n");
        }

        if (updatedMeetingLink != null && !updatedMeetingLink.isBlank()) {
            message.append("Join Link: <a href=\"").append(updatedMeetingLink).append("\">Join Google Meet</a>\n");
        }

        if (updatedGuestInfo != null && !updatedGuestInfo.isBlank()) {
            message.append("Updated Participants: ").append(updatedGuestInfo).append("\n");
        }

        message.append("\nPowered by: Slotik");

        TelegramMessageDTO dto = new TelegramMessageDTO(chatId, message.toString());
        sendMessage(dto);
    }

    public void sendBookingUpdateNotification(String chatId,
                                              String meetingName,
                                              String dateTime,
                                              String meetingLink,
                                              String optionalDescription) {
        StringBuilder message = new StringBuilder("🔄 Booking Updated!\n\n" +
                "Your booking has been successfully updated. Here are the new details:\n\n");

        if (meetingName != null && !meetingName.isBlank()) {
            message.append("Meeting Name: ").append(meetingName).append("\n");
        }

        if (dateTime != null && !dateTime.isBlank()) {
            message.append("New Date & Time: ").append(dateTime).append("\n");
        }

        if (meetingLink != null && !meetingLink.isBlank()) {
            message.append("Join Link: <a href=\"")
                    .append(meetingLink)
                    .append("\">Join Google Meet</a>\n");
        }

        if (optionalDescription != null && !optionalDescription.isBlank()) {
            message.append("Details: ").append(optionalDescription).append("\n");
        }

        message.append("\n📢 Reminder notifications will be sent 10 minutes before the call.\n\n")
                .append("Powered by: Slotik");

        TelegramMessageDTO dto = new TelegramMessageDTO(chatId, message.toString());
        sendMessage(dto);
    }

    public void sendMeetingUpdateNotification(String chatId,
                                              String meetingName,
                                              String dateTime,
                                              String meetingLink,
                                              double paymentAmount,
                                              String optionalDescription) {
        StringBuilder message = new StringBuilder();
        message.append("🔄 Meeting Updated!\n")
                .append("A meeting with you has been updated. New details:\n\n");

        if (meetingName != null && !meetingName.isBlank()) {
            message.append("Meeting Name: ").append(meetingName).append("\n");
        }
        if (dateTime != null && !dateTime.isBlank()) {
            message.append("New Date & Time: ").append(dateTime).append("\n");
        }
        if (meetingLink != null && !meetingLink.isBlank()) {
            message.append("Join Link: <a href=\"").append(meetingLink).append("\">Join Google Meet</a>\n");
        }
        if (paymentAmount > 0) {
            message.append("Price: ").append(paymentAmount).append(" $\n");
        }
        if (optionalDescription != null && !optionalDescription.isBlank()) {
            message.append("Details: ").append(optionalDescription).append("\n");
        }

        message.append("\nPowered by: Slotik");

        TelegramMessageDTO dto = new TelegramMessageDTO(chatId, message.toString());
        sendMessage(dto);
    }
}