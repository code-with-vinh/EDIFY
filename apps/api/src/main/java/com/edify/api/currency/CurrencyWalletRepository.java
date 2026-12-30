package com.edify.api.currency;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface CurrencyWalletRepository extends JpaRepository<CurrencyWallet, Long> {
    Optional<CurrencyWallet> findByUserId(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CurrencyWallet> findForUpdateByUserId(UUID userId);
}
