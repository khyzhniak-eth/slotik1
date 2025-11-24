package com.api.Slotik.repository;

import com.api.Slotik.model.WalletConnectLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WalletConnectLogRepository extends JpaRepository<WalletConnectLog, String> {
    Optional<WalletConnectLog> findById(String id);
}
