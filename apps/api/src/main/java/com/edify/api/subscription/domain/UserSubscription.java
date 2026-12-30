package com.edify.api.subscription.domain;

import java.time.Instant;

import com.edify.api.payment.domain.PaymentOrder;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_subscriptions")
public class UserSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SubscriptionStatus status = SubscriptionStatus.FREE;

    @Column(name = "current_period_start")
    private Instant currentPeriodStart;

    @Column(name = "current_period_end")
    private Instant currentPeriodEnd;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_payment_order_id")
    private PaymentOrder sourcePaymentOrder;

    @Column(name = "last_extended_at")
    private Instant lastExtendedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected UserSubscription() {
    }

    public UserSubscription(User user) {
        this.user = user;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public Instant getCurrentPeriodStart() {
        return currentPeriodStart;
    }

    public Instant getCurrentPeriodEnd() {
        return currentPeriodEnd;
    }

    public PaymentOrder getSourcePaymentOrder() {
        return sourcePaymentOrder;
    }

    public boolean isActiveAt(Instant now) {
        return status == SubscriptionStatus.ACTIVE
                && currentPeriodEnd != null
                && currentPeriodEnd.isAfter(now);
    }

    public void activateOrExtend(SubscriptionPlan plan, PaymentOrder sourceOrder, Instant verifiedAt) {
        Instant start = isActiveAt(verifiedAt) ? currentPeriodEnd : verifiedAt;
        this.status = SubscriptionStatus.ACTIVE;
        this.currentPeriodStart = this.currentPeriodStart == null || !isActiveAt(verifiedAt) ? verifiedAt : this.currentPeriodStart;
        this.currentPeriodEnd = start.plusSeconds(plan.getDurationDays() * 86_400L);
        this.sourcePaymentOrder = sourceOrder;
        this.lastExtendedAt = verifiedAt;
        this.updatedAt = verifiedAt;
    }
}
