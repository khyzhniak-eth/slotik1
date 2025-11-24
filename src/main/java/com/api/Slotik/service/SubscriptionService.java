package com.api.Slotik.service;

import com.api.Slotik.dto.UserAvailableDto;
import com.api.Slotik.model.Subscription;
import com.api.Slotik.dto.SubscriptionDTO;
import com.api.Slotik.dto.SubscriptionLimitsDto;
import com.api.Slotik.repository.SubscriptionsRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class SubscriptionService {

    private final SubscriptionsRepository subscriptionRepository;
    private final AuthService authService;
    private final EventService eventService;


    @Value("${amount.events.free.subscription}")
    private String MAX_EVENTS_FREE;

    @Value("${amount.accounts.free.subscription}")
    private String MAX_ACCOUNTS_FREE;

    @Value("${amount.events.premium.subscription}")
    private String MAX_EVENTS_PREMIUM;

    @Value("${amount.accounts.premium.subscription}")
    private String MAX_ACCOUNTS_PREMIUM;


    public SubscriptionService(SubscriptionsRepository subscriptionRepository, AuthService authService, EventService eventService) {
        this.subscriptionRepository = subscriptionRepository;
        this.authService = authService;
        this.eventService = eventService;
    }

    public SubscriptionDTO getCurrentSubscription(Long telegramId) {
        Optional<Subscription> subscriptionOpt = subscriptionRepository.findByTelegramId(telegramId);

        if (subscriptionOpt.isEmpty() || subscriptionOpt.get().getExpiry().isBefore(LocalDateTime.now())) {
            return new SubscriptionDTO("Free", null);
        }

        Subscription subscription = subscriptionOpt.get();
        return new SubscriptionDTO("Premium", subscription.getExpiry().toString());
    }

    public void addPremium(Long telegramId) {
        Optional<Subscription> existingSubscription = subscriptionRepository.findByTelegramId(telegramId);

        Subscription subscription;
        if (existingSubscription.isPresent()) {
            subscription = existingSubscription.get();
        } else {
            subscription = new Subscription();
            subscription.setTelegramId(telegramId);
        }

        LocalDateTime now = LocalDateTime.now();
        if (subscription.getExpiry() != null && subscription.getExpiry().isAfter(now)) {
            subscription.setExpiry(subscription.getExpiry().plusYears(1));
        } else {
            subscription.setExpiry(now.plusYears(1));
        }

        subscriptionRepository.save(subscription);
        new SubscriptionDTO("Premium", subscription.getExpiry().toString());
    }

    public SubscriptionLimitsDto getSubscriptionLimits(Long telegramId) {
        Optional<Subscription> subscriptionOpt = subscriptionRepository.findByTelegramId(telegramId);

        SubscriptionLimitsDto limits = new SubscriptionLimitsDto();

        if (subscriptionOpt.isEmpty() || subscriptionOpt.get().getExpiry().isBefore(LocalDateTime.now())) {
            limits.setAccountLimit(Integer.parseInt(MAX_ACCOUNTS_FREE));
            limits.setEventLimit(Integer.parseInt(MAX_EVENTS_FREE));
        } else {
            limits.setAccountLimit(Integer.parseInt(MAX_ACCOUNTS_PREMIUM));
            limits.setEventLimit(Integer.parseInt(MAX_EVENTS_PREMIUM));
        }

        return limits;
    }

    public UserAvailableDto getUserAvailable(Long telegramId) {
        SubscriptionLimitsDto limits = getSubscriptionLimits(telegramId);
        long currentAccounts = authService.getActiveAccountCount(telegramId);
        long currentEvents = eventService.countAllEventsByTelegramId(telegramId);

        return new UserAvailableDto((int) (limits.getAccountLimit() - currentAccounts), (int) (limits.getEventLimit() - currentEvents));
    }

}
