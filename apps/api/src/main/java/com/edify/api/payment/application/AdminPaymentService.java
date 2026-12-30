package com.edify.api.payment.application;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.payment.presentation.dto.AdminSubscriptionResponse;
import com.edify.api.payment.presentation.dto.PaymentOrderResponse;
import com.edify.api.subscription.domain.UserSubscription;
import com.edify.api.subscription.infrastructure.UserSubscriptionRepository;

@Service
public class AdminPaymentService {

    private final PaymentOrderRepository paymentOrderRepository;
    private final UserSubscriptionRepository subscriptionRepository;
    private final PaymentMapper paymentMapper;

    public AdminPaymentService(
            PaymentOrderRepository paymentOrderRepository,
            UserSubscriptionRepository subscriptionRepository,
            PaymentMapper paymentMapper) {
        this.paymentOrderRepository = paymentOrderRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentMapper = paymentMapper;
    }

    @Transactional(readOnly = true)
    public List<PaymentOrderResponse> listOrders() {
        return paymentOrderRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(paymentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminSubscriptionResponse> listSubscriptions() {
        Instant now = Instant.now();
        return subscriptionRepository.findAll().stream()
                .sorted(Comparator.comparing(UserSubscription::getCurrentPeriodEnd, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(subscription -> new AdminSubscriptionResponse(
                        subscription.getUser().getId(),
                        subscription.getUser().getEmail(),
                        subscription.getUser().getUsername(),
                        subscription.getStatus(),
                        subscription.isActiveAt(now),
                        subscription.getCurrentPeriodStart(),
                        subscription.getCurrentPeriodEnd(),
                        subscription.getSourcePaymentOrder() == null ? null : subscription.getSourcePaymentOrder().getId()))
                .toList();
    }
}
