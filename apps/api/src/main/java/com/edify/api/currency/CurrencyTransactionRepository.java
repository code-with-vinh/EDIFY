package com.edify.api.currency;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CurrencyTransactionRepository extends JpaRepository<CurrencyTransaction, Long> {
    List<CurrencyTransaction> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<CurrencyTransaction> findByDeduplicationKey(String deduplicationKey);
}
