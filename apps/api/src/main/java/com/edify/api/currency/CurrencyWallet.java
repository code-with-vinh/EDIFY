package com.edify.api.currency;

import java.time.Instant;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "currency_wallets")
public class CurrencyWallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private int balance;

    @Column(name = "total_earned", nullable = false)
    private int totalEarned;

    @Column(name = "total_spent", nullable = false)
    private int totalSpent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Version
    private long version;

    protected CurrencyWallet() {
    }

    public CurrencyWallet(User user) {
        this.user = user;
    }

    public void earn(int amount) {
        this.balance += amount;
        this.totalEarned += amount;
        this.updatedAt = Instant.now();
    }

    public void spend(int amount) {
        if (balance < amount) {
            throw new InsufficientCurrencyException("Not enough Nón Lá");
        }
        this.balance -= amount;
        this.totalSpent += amount;
        this.updatedAt = Instant.now();
    }

    public void refund(int amount) {
        this.balance += amount;
        this.updatedAt = Instant.now();
    }

    public void adjust(int amount) {
        this.balance += amount;
        if (this.balance < 0) {
            throw new IllegalArgumentException("Currency balance cannot be negative");
        }
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public int getBalance() { return balance; }
    public int getTotalEarned() { return totalEarned; }
    public int getTotalSpent() { return totalSpent; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
