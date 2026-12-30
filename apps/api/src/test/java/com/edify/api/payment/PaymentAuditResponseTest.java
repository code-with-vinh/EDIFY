package com.edify.api.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.edify.api.payment.application.PaymentMapper;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.domain.PaymentTransaction;
import com.edify.api.subscription.domain.SubscriptionPlan;

class PaymentAuditResponseTest {

    @Test
    void paymentAuditSerializationExposesOnlySafeSummaryFields() {
        PaymentTransaction transaction = new PaymentTransaction(
                null,
                "event-1",
                "sepay-ref",
                "WEBHOOK",
                "PAID",
                Map.of("orderCode", "ORDER-1", "status", "PAID", "reference", "sepay-ref"),
                true,
                "idem-1",
                true);

        assertThat(transaction.getRawSummary())
                .containsOnlyKeys("orderCode", "status", "reference")
                .doesNotContainKeys("apiKey", "checksumKey", "cardNumber", "bankAccount");

        var plan = plan();
        var order = new PaymentOrder("ORDER-AUDIT", null, plan);
        order.markSuccess("Verified SePay webhook ref", java.time.Instant.now());
        var response = new PaymentMapper().toResponse(order);

        assertThat(response.verificationSummary()).contains("Verified");
        assertThat(response).hasNoNullFieldsOrPropertiesExcept("id", "providerReference");
    }

    private SubscriptionPlan plan() {
        try {
            var constructor = SubscriptionPlan.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            SubscriptionPlan plan = constructor.newInstance();
            ReflectionTestUtils.setField(plan, "id", 1L);
            ReflectionTestUtils.setField(plan, "code", "AUDIT_PLAN");
            ReflectionTestUtils.setField(plan, "name", "Audit Plan");
            ReflectionTestUtils.setField(plan, "durationDays", 30);
            ReflectionTestUtils.setField(plan, "priceAmount", new java.math.BigDecimal("99000"));
            ReflectionTestUtils.setField(plan, "currency", "VND");
            ReflectionTestUtils.setField(plan, "benefits", java.util.List.of("Premium content"));
            return plan;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
