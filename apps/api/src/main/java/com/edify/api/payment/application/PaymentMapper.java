package com.edify.api.payment.application;

import org.springframework.stereotype.Component;

import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.presentation.dto.PaymentOrderResponse;
import com.edify.api.subscription.presentation.dto.SubscriptionPlanResponse;

@Component
public class PaymentMapper {

    public PaymentOrderResponse toResponse(PaymentOrder order) {
        var plan = order.getPlan();
        return new PaymentOrderResponse(
                order.getId(),
                order.getOrderCode(),
                new SubscriptionPlanResponse(
                        plan.getId(),
                        plan.getCode(),
                        plan.getName(),
                        plan.getDurationDays(),
                        plan.getPriceAmount(),
                        plan.getCurrency(),
                        plan.getBenefits()),
                order.getAmount(),
                order.getCurrency(),
                order.getStatus(),
                order.getProviderReference(),
                order.getVerificationSummary(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}
