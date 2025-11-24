package com.api.Slotik.repository;

import com.api.Slotik.model.Phantom.Wallet;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface WalletRepository extends CrudRepository<Wallet, Long> {
    Optional<Wallet> findByTelegramIdAndIsActiveTrue(Long telegramId);
}
