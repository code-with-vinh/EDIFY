package com.edify.api.subscription.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.subscription.domain.SubscriptionPlan;
import com.edify.api.subscription.domain.SubscriptionStatus;
import com.edify.api.subscription.domain.UserSubscription;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.subscription.infrastructure.UserSubscriptionRepository;
import com.edify.api.subscription.presentation.dto.SubscriptionPlanResponse;
import com.edify.api.subscription.presentation.dto.UserSubscriptionResponse;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class SubscriptionService {

    private final SubscriptionPlanRepository planRepository;
    private final UserSubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;

    public SubscriptionService(
            SubscriptionPlanRepository planRepository,
            UserSubscriptionRepository subscriptionRepository,
            UserRepository userRepository) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<SubscriptionPlanResponse> listActivePlans() {
        return planRepository.findByActiveTrueOrderBySortOrderAscIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SubscriptionPlan getActivePlan(Long planId) {
        return planRepository.findById(planId)
                .filter(SubscriptionPlan::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Active subscription plan was not found"));
    }

    @Transactional(readOnly = true)
    public UserSubscriptionResponse getCurrentSubscription(UUID userId) {
        return subscriptionRepository.findByUserId(userId)
                .map(subscription -> toResponse(subscription, Instant.now()))
                .orElse(new UserSubscriptionResponse(SubscriptionStatus.FREE, false, null, null, null));
    }

    @Transactional
    public boolean activateFromVerifiedPayment(UUID userId, SubscriptionPlan plan, PaymentOrder order, Instant verifiedAt) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Learner was not found"));
        UserSubscription subscription = subscriptionRepository.findByUserId(userId)
                .orElseGet(() -> new UserSubscription(user));
        subscription.activateOrExtend(plan, order, verifiedAt);
        subscriptionRepository.save(subscription);
        return true;
    }

    private SubscriptionPlanResponse toResponse(SubscriptionPlan plan) {
        return new SubscriptionPlanResponse(
                plan.getId(),
                plan.getCode(),
                plan.getName(),
                plan.getDurationDays(),
                plan.getPriceAmount(),
                plan.getCurrency(),
                plan.getBenefits());
    }

    private UserSubscriptionResponse toResponse(UserSubscription subscription, Instant now) {
        Long sourceOrderId = subscription.getSourcePaymentOrder() == null
                ? null
                : subscription.getSourcePaymentOrder().getId();
        return new UserSubscriptionResponse(
                subscription.getStatus(),
                subscription.isActiveAt(now),
                subscription.getCurrentPeriodStart(),
                subscription.getCurrentPeriodEnd(),
                sourceOrderId);
    }
}
