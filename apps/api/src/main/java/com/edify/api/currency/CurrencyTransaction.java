package com.edify.api.currency;

import java.time.Instant;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "currency_transactions")
public class CurrencyTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CurrencyTransactionType type;

    @Column(nullable = false)
    private int amount;

    @Column(name = "source_type", nullable = false, length = 80)
    private String sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "balance_after", nullable = false)
    private int balanceAfter;

    @Column(name = "deduplication_key", unique = true, length = 255)
    private String deduplicationKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected CurrencyTransaction() {
    }

    public CurrencyTransaction(
            User user,
            CurrencyTransactionType type,
            int amount,
            String sourceType,
            Long sourceId,
            String description,
            int balanceAfter,
            String deduplicationKey) {
        this.user = user;
        this.type = type;
        this.amount = amount;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.description = description;
        this.balanceAfter = balanceAfter;
        this.deduplicationKey = deduplicationKey;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public CurrencyTransactionType getType() { return type; }
    public int getAmount() { return amount; }
    public String getSourceType() { return sourceType; }
    public Long getSourceId() { return sourceId; }
    public String getDescription() { return description; }
    public int getBalanceAfter() { return balanceAfter; }
    public String getDeduplicationKey() { return deduplicationKey; }
    public Instant getCreatedAt() { return createdAt; }
}
