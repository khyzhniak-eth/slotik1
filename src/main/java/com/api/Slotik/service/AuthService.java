package com.api.Slotik.service;

import com.api.Slotik.dto.GoogleUserInfo;
import com.api.Slotik.dto.SubscriptionLimitsDto;
import com.api.Slotik.model.*;
import com.api.Slotik.repository.GoogleAccountsRepository;
import com.api.Slotik.repository.UserAvailabilityRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.PropertySource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.util.LinkedMultiValueMap;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@PropertySource("application.properties")
public class AuthService {
    private final GoogleAccountsRepository googleAccountsRepository;
    private final RestTemplate restTemplate;
    private final SubscriptionService subscriptionService;
    private final UserAvailabilityService userAvailabilityService;
    private final UserAvailabilityRepository userAvailabilityRepository;

    @Value("${google.auth.clientId}")
    private String CLIENT_ID;

    @Value("${google.auth.clientSecret}")
    private String CLIENT_SECRET;

    @Value("${redirect.url}")
    private String REDIRECT_URI;

    public AuthService(GoogleAccountsRepository googleAccountsRepository, @Lazy SubscriptionService subscriptionService, UserAvailabilityService userAvailabilityService, UserAvailabilityRepository userAvailabilityRepository) {
        this.googleAccountsRepository = googleAccountsRepository;
        this.subscriptionService = subscriptionService;
        this.userAvailabilityService = userAvailabilityService;
        this.restTemplate = new RestTemplate();
        this.userAvailabilityRepository = userAvailabilityRepository;
    }

    public String getGoogleOAuthUrl(Long telegramId) {
        String scope = String.join(" ",
                "https://www.googleapis.com/auth/calendar",
                "https://www.googleapis.com/auth/calendar.events",
                "email",
                "profile");

        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + URLEncoder.encode(CLIENT_ID, StandardCharsets.UTF_8)
                + "&redirect_uri=" + URLEncoder.encode(REDIRECT_URI + "/webapp/api/auth/oauth/callback", StandardCharsets.UTF_8)
                + "&response_type=code"
                + "&scope=" + URLEncoder.encode(scope, StandardCharsets.UTF_8)
                + "&access_type=offline"
                + "&prompt=consent"
                + (telegramId != null ? "&state=" + URLEncoder.encode(String.valueOf(telegramId), StandardCharsets.UTF_8) : "");
    }

    public String processGoogleCallback(String code, String state) throws IOException, InterruptedException {
        Map<String, Object> tokens = exchangeCodeForTokens(code);

        String accessToken = (String) tokens.get("access_token");
        String refreshToken = (String) tokens.get("refresh_token");
        Integer expiresIn = (Integer) tokens.get("expires_in");

        if (!tokens.containsKey("scope") || !tokens.get("scope").toString().contains("https://www.googleapis.com/auth/calendar")) {
            throw new RuntimeException("User did not grant permissions for Google Calendar");
        }

        GoogleUserInfo userInfo = fetchUserInfo(accessToken);

        if (state != null && !state.isEmpty()) {
            Long telegramId = Long.parseLong(state);
            userInfo.setTelegramId(telegramId);
            saveOrUpdateUser(userInfo, accessToken, refreshToken, expiresIn);
        }

        return userInfo.getEmail();
    }

    private Map<String, Object> exchangeCodeForTokens(String code) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        LinkedMultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("code", code);
        body.add("client_id", CLIENT_ID);
        body.add("client_secret", CLIENT_SECRET);
        body.add("redirect_uri", REDIRECT_URI + "/webapp/api/auth/oauth/callback");
        body.add("grant_type", "authorization_code");

        HttpEntity<LinkedMultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        try {
            return restTemplate.postForObject("https://oauth2.googleapis.com/token", request, Map.class);
        } catch (HttpClientErrorException e) {
            throw new RuntimeException("Failed to exchange code for tokens: " + e.getResponseBodyAsString());
        }
    }

    private GoogleUserInfo fetchUserInfo(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            return restTemplate.exchange(
                    "https://www.googleapis.com/oauth2/v3/userinfo",
                    HttpMethod.GET,
                    entity,
                    GoogleUserInfo.class
            ).getBody();
        } catch (HttpClientErrorException e) {
            throw new RuntimeException("Failed to fetch user info: " + e.getResponseBodyAsString());
        }
    }

    private void saveOrUpdateUser(GoogleUserInfo userInfo, String accessToken, String refreshToken, Integer expiresIn) {
        GoogleAccount account = googleAccountsRepository.findByEmail(userInfo.getEmail())
                .orElse(new GoogleAccount());

        account.setName(userInfo.getName());
        account.setPicture(userInfo.getPicture());
        account.setTelegramId(userInfo.getTelegramId());
        account.setEmail(userInfo.getEmail());
        account.setAccessToken(accessToken);
        account.setLogout(false);
        account.setRefreshToken(refreshToken);
        account.setTokenExpiry(LocalDateTime.now().plusSeconds(expiresIn));

        List<GoogleAccount> existingAccounts = googleAccountsRepository.findByTelegramIdAndLogout(userInfo.getTelegramId(), false);
        for (GoogleAccount existingAccount : existingAccounts) {
            existingAccount.setPrimary(false);
            googleAccountsRepository.save(existingAccount);
        }

        account.setPrimary(true);

        String id = googleAccountsRepository.save(account).getId();


            UserAvailability availability = userAvailabilityRepository.findByCalendarId(id)
                    .orElse(new UserAvailability());
            availability.setCalendarId(id);
            userAvailabilityService.resetUserAvailability(id);


    }

    public String getCalendarTimeZone(String accountId) throws Exception {
        String accessToken = getAccessTokenForAccountId(accountId);

        String url = "https://www.googleapis.com/calendar/v3/calendars/primary";
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Authorization", "Bearer " + accessToken);

        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            throw new RuntimeException("Failed : HTTP error code : " + responseCode);
        }

        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);

            String json = sb.toString();
            int idx = json.indexOf("\"timeZone\"");
            if (idx != -1) {
                int start = json.indexOf('"', idx + 11) + 1;
                int end = json.indexOf('"', start);
                return json.substring(start, end);
            }
        }
        return null;
    }

    public String getAccessTokenForAccountId(String accountId) {
        GoogleAccount account = googleAccountsRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (account.getTokenExpiry() != null && account.getTokenExpiry().isAfter(LocalDateTime.now())) {
            return account.getAccessToken();
        } else {
            String newAccessToken = refreshAccessToken(account.getRefreshToken());
            account.setAccessToken(newAccessToken);
            account.setTokenExpiry(LocalDateTime.now().plusSeconds(3600));
            googleAccountsRepository.save(account);
            return newAccessToken;
        }
    }

    private String refreshAccessToken(String refreshToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        LinkedMultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("refresh_token", refreshToken);
        body.add("client_id", CLIENT_ID);
        body.add("client_secret", CLIENT_SECRET);
        body.add("grant_type", "refresh_token");

        HttpEntity<LinkedMultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        try {
            Map<String, Object> response = restTemplate.postForObject("https://oauth2.googleapis.com/token", request, Map.class);
            return (String) response.get("access_token");
        } catch (HttpClientErrorException e) {
            throw new RuntimeException("Failed to refresh access token: " + e.getResponseBodyAsString());
        }
    }

    public List<GoogleAccount> getAllUsersForTelegramId(Long telegramId) {
        SubscriptionLimitsDto limits = subscriptionService.getSubscriptionLimits(telegramId);
        int accountLimit = limits.getAccountLimit();
        List<GoogleAccount> accounts = googleAccountsRepository.findByTelegramIdAndLogout(telegramId, false);
        return accounts.size() > accountLimit ? accounts.subList(0, accountLimit) : accounts;
    }

    public boolean isFirstAccount(Long telegramId) {
        List<GoogleAccount> accounts = googleAccountsRepository.findByTelegramIdAndLogout(telegramId, false);
        return accounts.size() == 1;
    }

    public boolean deleteAccountById(String accountId) {
        if (googleAccountsRepository.existsById(accountId)) {
            GoogleAccount googleAccount = googleAccountsRepository.findById(accountId).get();
            boolean wasPrimary = googleAccount.isPrimary();
            Long telegramId = googleAccount.getTelegramId();

            googleAccount.setLogout(true);
            googleAccount.setPrimary(false);
            googleAccountsRepository.save(googleAccount);

            if (wasPrimary) {
                List<GoogleAccount> remainingAccounts = googleAccountsRepository.findByTelegramIdAndLogout(telegramId, false);
                if (!remainingAccounts.isEmpty()) {
                    GoogleAccount newPrimary = remainingAccounts.get(0);
                    newPrimary.setPrimary(true);
                    googleAccountsRepository.save(newPrimary);
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public long getActiveAccountCount(Long telegramId) {
        return googleAccountsRepository.countByTelegramIdAndLogout(telegramId, false);
    }

    public void setPrimaryAccount(String accountId, Long telegramId) {
        List<GoogleAccount> allAccounts = googleAccountsRepository.findByTelegramIdAndLogout(telegramId, false);
        for (GoogleAccount account : allAccounts) {
            account.setPrimary(false);
            googleAccountsRepository.save(account);
        }

        GoogleAccount selectedAccount = googleAccountsRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        if (!selectedAccount.getTelegramId().equals(telegramId)) {
            throw new RuntimeException("Access denied: this account does not belong to the provided telegramId");
        }

        selectedAccount.setPrimary(true);
        googleAccountsRepository.save(selectedAccount);
    }

    public GoogleAccount getPrimaryAccount(Long telegramId) {
        return googleAccountsRepository.findByTelegramIdAndLogoutAndIsPrimary(telegramId, false, true)
                .orElse(null);
    }
}
