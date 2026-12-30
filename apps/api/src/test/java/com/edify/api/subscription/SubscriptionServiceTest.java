package com.edify.api.subscription;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.subscription.application.SubscriptionService;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.subscription.infrastructure.UserSubscriptionRepository;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SubscriptionServiceTest {

    @Autowired private SubscriptionService subscriptionService;
    @Autowired private SubscriptionPlanRepository planRepository;
    @Autowired private UserSubscriptionRepository subscriptionRepository;
    @Autowired private PaymentOrderRepository orderRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void listsOnlyActivePlansAndExtendsExistingSubscriptionFromCurrentExpiry() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "sub-" + System.nanoTime());
        var weekly = TestFixtures.plan(planRepository, "TEST_WEEKLY_" + System.nanoTime(), 7, "50000");
        var order = orderRepository.save(new PaymentOrder("ORDER-SUB-" + System.nanoTime(), user, weekly));

        assertThat(subscriptionService.listActivePlans())
                .extracting("id")
                .contains(weekly.getId());

        Instant firstVerifiedAt = Instant.parse("2026-05-01T00:00:00Z");
        subscriptionService.activateFromVerifiedPayment(user.getId(), weekly, order, firstVerifiedAt);
        Instant firstEnd = subscriptionRepository.findByUserId(user.getId()).orElseThrow().getCurrentPeriodEnd();

        subscriptionService.activateFromVerifiedPayment(user.getId(), weekly, order, firstVerifiedAt.plusSeconds(60));

        var subscription = subscriptionRepository.findByUserId(user.getId()).orElseThrow();
        assertThat(subscription.getCurrentPeriodStart()).isEqualTo(firstVerifiedAt);
        assertThat(subscription.getCurrentPeriodEnd()).isEqualTo(firstEnd.plusSeconds(7 * 86_400L));
    }
}
