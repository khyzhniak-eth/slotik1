package com.api.Slotik.repository;

import com.api.Slotik.model.Subscription;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface SubscriptionsRepository extends CrudRepository<Subscription, String> {
    Optional<Subscription> findByTelegramId(Long telegramId);
}
