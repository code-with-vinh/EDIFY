package com.edify.api.subscription.presentation;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.security.CurrentUser;
import com.edify.api.subscription.application.SubscriptionService;
import com.edify.api.subscription.presentation.dto.SubscriptionPlanResponse;
import com.edify.api.subscription.presentation.dto.UserSubscriptionResponse;

@RestController
@RequestMapping("/api/v1")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    public SubscriptionController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/subscription/plans")
    public List<SubscriptionPlanResponse> listPlans() {
        return subscriptionService.listActivePlans();
    }

    @GetMapping("/me/subscription")
    public UserSubscriptionResponse currentSubscription(@AuthenticationPrincipal CurrentUser currentUser) {
        return subscriptionService.getCurrentSubscription(currentUser.id());
    }
}
