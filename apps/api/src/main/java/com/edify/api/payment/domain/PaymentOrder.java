package com.edify.api.payment.domain;

import java.math.BigDecimal;
import java.time.Instant;

import com.edify.api.subscription.domain.SubscriptionPlan;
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
@Table(name = "payment_orders")
public class PaymentOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_code", nullable = false, unique = true, length = 80)
    private String orderCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "learner_user_id", nullable = false)
    private User learner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subscription_plan_id", nullable = false)
    private SubscriptionPlan plan;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentOrderStatus status = PaymentOrderStatus.PENDING;

    @Column(name = "payos_payment_link_id", length = 120)
    private String providerPaymentLinkId;

    @Column(name = "payos_checkout_url", columnDefinition = "text")
    private String checkoutUrl;

    @Column(name = "payos_reference", length = 120)
    private String providerReference;

    @Column(name = "verification_summary", columnDefinition = "text")
    private String verificationSummary;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    protected PaymentOrder() {
    }

    public PaymentOrder(String orderCode, User learner, SubscriptionPlan plan) {
        this.orderCode = orderCode;
        this.learner = learner;
        this.plan = plan;
        this.amount = plan.getPriceAmount();
        this.currency = plan.getCurrency();
    }

    public Long getId() {
        return id;
    }

    public String getOrderCode() {
        return orderCode;
    }

    public User getLearner() {
        return learner;
    }

    public SubscriptionPlan getPlan() {
        return plan;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentOrderStatus getStatus() {
        return status;
    }

    public String getCheckoutUrl() {
        return checkoutUrl;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public String getVerificationSummary() {
        return verificationSummary;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public void attachCheckout(SepayCheckoutSession session) {
        this.providerPaymentLinkId = session.paymentLinkId();
        this.checkoutUrl = session.checkoutUrl();
        this.providerReference = session.reference();
        this.status = PaymentOrderStatus.CHECKOUT_OPENED;
        this.updatedAt = Instant.now();
    }

    public void markSuccess(String summary, Instant paidAt) {
        this.status = PaymentOrderStatus.SUCCESS;
        this.verificationSummary = summary;
        this.paidAt = paidAt;
        this.updatedAt = paidAt;
    }

    public void markCancelled(String summary) {
        this.status = PaymentOrderStatus.CANCELLED;
        this.verificationSummary = summary;
        this.cancelledAt = Instant.now();
        this.updatedAt = this.cancelledAt;
    }

    public void markFailed(String summary) {
        this.status = PaymentOrderStatus.FAILED;
        this.verificationSummary = summary;
        this.updatedAt = Instant.now();
    }
}
