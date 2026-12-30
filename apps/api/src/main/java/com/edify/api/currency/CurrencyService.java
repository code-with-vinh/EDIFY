package com.edify.api.currency;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.currency.dto.CurrencyTransactionResponse;
import com.edify.api.currency.dto.CurrencyWalletResponse;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class CurrencyService {

    private final CurrencyWalletRepository walletRepository;
    private final CurrencyTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public CurrencyService(
            CurrencyWalletRepository walletRepository,
            CurrencyTransactionRepository transactionRepository,
            UserRepository userRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public CurrencyWalletResponse wallet(UUID userId) {
        return walletRepository.findByUserId(userId)
                .map(this::toWalletResponse)
                .orElseGet(() -> new CurrencyWalletResponse(null, userId, 0, 0, 0));
    }

    @Transactional
    public CurrencyTransaction refund(UUID userId, int amount, String sourceType, Long sourceId, String description, String deduplicationKey) {
        if (amount < 0) {
            throw new IllegalArgumentException("Currency amount must not be negative");
        }
        if (hasExistingDeduplicationKey(deduplicationKey)) {
            throw new IllegalArgumentException("Currency transaction already exists");
        }
        CurrencyWallet wallet = walletForUpdate(userId);
        wallet.refund(amount);
        return transactionRepository.save(new CurrencyTransaction(
                wallet.getUser(),
                CurrencyTransactionType.REFUND,
                amount,
                sourceType,
                sourceId,
                description,
                wallet.getBalance(),
                deduplicationKey));
    }

    @Transactional
    public CurrencyTransaction adjust(UUID userId, int amount, String sourceType, Long sourceId, String description, String deduplicationKey) {
        if (amount < 0) {
            throw new IllegalArgumentException("Currency amount must not be negative");
        }
        if (hasExistingDeduplicationKey(deduplicationKey)) {
            throw new IllegalArgumentException("Currency transaction already exists");
        }
        CurrencyWallet wallet = walletForUpdate(userId);
        wallet.adjust(amount);
        return transactionRepository.save(new CurrencyTransaction(
                wallet.getUser(),
                CurrencyTransactionType.ADJUST,
                amount,
                sourceType,
                sourceId,
                description,
                wallet.getBalance(),
                deduplicationKey));
    }

    @Transactional(readOnly = true)
    public List<CurrencyTransactionResponse> transactions(UUID userId) {
        return transactionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toTransactionResponse)
                .toList();
    }

    @Transactional
    public Optional<CurrencyTransaction> earn(
            UUID userId,
            int amount,
            String sourceType,
            Long sourceId,
            String description,
            String deduplicationKey) {
        if (amount <= 0) {
            return Optional.empty();
        }
        if (hasExistingDeduplicationKey(deduplicationKey)) {
            return Optional.empty();
        }
        CurrencyWallet wallet = walletForUpdate(userId);
        wallet.earn(amount);
        try {
            return Optional.of(transactionRepository.save(new CurrencyTransaction(
                    wallet.getUser(),
                    CurrencyTransactionType.EARN,
                    amount,
                    sourceType,
                    sourceId,
                    description,
                    wallet.getBalance(),
                    deduplicationKey)));
        } catch (DataIntegrityViolationException duplicate) {
            return Optional.empty();
        }
    }

    @Transactional
    public CurrencyTransaction spend(UUID userId, int amount, String sourceType, Long sourceId, String description, String deduplicationKey) {
        if (amount < 0) {
            throw new IllegalArgumentException("Currency amount must not be negative");
        }
        if (hasExistingDeduplicationKey(deduplicationKey)) {
            throw new IllegalArgumentException("Currency transaction already exists");
        }
        CurrencyWallet wallet = walletForUpdate(userId);
        if (amount > 0) {
            wallet.spend(amount);
        }
        return transactionRepository.save(new CurrencyTransaction(
                wallet.getUser(),
                CurrencyTransactionType.SPEND,
                amount,
                sourceType,
                sourceId,
                description,
                wallet.getBalance(),
                deduplicationKey));
    }

    private CurrencyWallet walletForUpdate(UUID userId) {
        return walletRepository.findForUpdateByUserId(userId).orElseGet(() -> walletRepository.save(new CurrencyWallet(user(userId))));
    }

    private boolean hasExistingDeduplicationKey(String deduplicationKey) {
        return deduplicationKey != null && transactionRepository.findByDeduplicationKey(deduplicationKey).isPresent();
    }

    private User user(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
    }

    public CurrencyWalletResponse toWalletResponse(CurrencyWallet wallet) {
        return new CurrencyWalletResponse(
                wallet.getId(),
                wallet.getUser().getId(),
                wallet.getBalance(),
                wallet.getTotalEarned(),
                wallet.getTotalSpent());
    }

    public CurrencyTransactionResponse toTransactionResponse(CurrencyTransaction transaction) {
        return new CurrencyTransactionResponse(
                transaction.getId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getSourceType(),
                transaction.getSourceId(),
                transaction.getDescription(),
                transaction.getBalanceAfter(),
                transaction.getDeduplicationKey(),
                transaction.getCreatedAt());
    }
}
