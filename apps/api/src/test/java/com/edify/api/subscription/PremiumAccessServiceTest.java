package com.edify.api.subscription;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.AccessLabel;
import com.edify.api.common.RoleCode;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.subscription.application.PremiumAccessService;
import com.edify.api.subscription.application.SubscriptionService;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PremiumAccessServiceTest {

    @Autowired private PremiumAccessService premiumAccessService;
    @Autowired private SubscriptionService subscriptionService;
    @Autowired private SubscriptionPlanRepository planRepository;
    @Autowired private PaymentOrderRepository orderRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void distinguishesFreeActiveAndExpiredLearners() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "premium-" + System.nanoTime());
        assertThat(premiumAccessService.canAccess(user.getId(), AccessLabel.FREE)).isTrue();
        assertThat(premiumAccessService.canAccess(user.getId(), AccessLabel.PREMIUM)).isFalse();

        var plan = TestFixtures.plan(planRepository, "PREMIUM_PLAN_" + System.nanoTime(), 30, "129000");
        var order = orderRepository.save(new PaymentOrder("ORDER-PREMIUM-" + System.nanoTime(), user, plan));
        subscriptionService.activateFromVerifiedPayment(user.getId(), plan, order, Instant.now());
        assertThat(premiumAccessService.canAccess(user.getId(), AccessLabel.PREMIUM)).isTrue();

        jdbcTemplate.update("update user_subscriptions set current_period_end = ? where user_id = ?",
                java.sql.Timestamp.from(Instant.now().minusSeconds(60)),
                user.getId());
        assertThat(premiumAccessService.canAccess(user.getId(), AccessLabel.PREMIUM)).isFalse();
    }
}
