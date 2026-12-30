package com.edify.api.payment.domain;

import java.time.Instant;
import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "payment_transactions")
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_order_id")
    private PaymentOrder paymentOrder;

    @Column(nullable = false, length = 30)
    private String provider = "SEPAY";

    @Column(name = "provider_event_id", length = 160)
    private String providerEventId;

    @Column(name = "payos_reference", length = 120)
    private String providerReference;

    @Column(name = "event_type", length = 80)
    private String eventType;

    @Column(length = 40)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_summary", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> rawSummary = Map.of();

    @Column(name = "signature_valid", nullable = false)
    private boolean signatureValid;

    @Column(name = "idempotency_key", unique = true, length = 180)
    private String idempotencyKey;

    @Column(name = "changed_subscription", nullable = false)
    private boolean changedSubscription;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    @Column(name = "processed_at")
    private Instant processedAt;

    protected PaymentTransaction() {
    }

    public PaymentTransaction(
            PaymentOrder paymentOrder,
            String providerEventId,
            String providerReference,
            String eventType,
            String status,
            Map<String, Object> rawSummary,
            boolean signatureValid,
            String idempotencyKey,
            boolean changedSubscription) {
        this.paymentOrder = paymentOrder;
        this.providerEventId = providerEventId;
        this.providerReference = providerReference;
        this.eventType = eventType;
        this.status = status;
        this.rawSummary = rawSummary;
        this.signatureValid = signatureValid;
        this.idempotencyKey = idempotencyKey;
        this.changedSubscription = changedSubscription;
        this.processedAt = Instant.now();
    }

    public String getEventType() {
        return eventType;
    }

    public Map<String, Object> getRawSummary() {
        return rawSummary;
    }

    public boolean isSignatureValid() {
        return signatureValid;
    }

    public boolean isChangedSubscription() {
        return changedSubscription;
    }
}
