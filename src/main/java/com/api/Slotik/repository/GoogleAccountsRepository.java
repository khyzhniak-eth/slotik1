package com.api.Slotik.repository;

import com.api.Slotik.model.GoogleAccount;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

@Repository
public interface GoogleAccountsRepository extends CrudRepository<GoogleAccount, String> {
    List<GoogleAccount> findByTelegramIdAndLogout(Long telegramId, boolean logout);
    Optional<GoogleAccount> findByEmail(String email);
    long countByTelegramIdAndLogout(Long telegramId, boolean logout);
    Optional<GoogleAccount> findByTelegramIdAndLogoutAndIsPrimary(Long telegramId, boolean logout, boolean isPrimary);

    @Query("SELECT g.email FROM GoogleAccount g WHERE g.telegramId = :telegramId AND g.logout = false AND g.isPrimary = true")
    Optional<String> findPrimaryEmailByTelegramId(@Param("telegramId") Long telegramId);
}
