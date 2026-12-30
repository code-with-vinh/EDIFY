package com.edify.api.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminPaymentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private PaymentOrderRepository orderRepository;
    @Autowired private SubscriptionPlanRepository planRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider tokenProvider;

    @Test
    void listsOrdersForAdminAndDeniesStaff() throws Exception {
        var plan = TestFixtures.plan(planRepository, "ADMIN_PAYMENT_PLAN_" + System.nanoTime(), 30, "99000");
        var learner = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "admin-payment-learner-" + System.nanoTime());
        orderRepository.save(new PaymentOrder("ADMIN-PAYMENT-ORDER-" + System.nanoTime(), learner, plan));
        var admin = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.ADMIN, "admin-payment-admin-" + System.nanoTime());
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "admin-payment-staff-" + System.nanoTime());

        mockMvc.perform(get("/api/v1/admin/payments/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TestFixtures.token(tokenProvider, admin, RoleCode.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderCode").exists());

        mockMvc.perform(get("/api/v1/admin/payments/orders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TestFixtures.token(tokenProvider, staff, RoleCode.STAFF)))
                .andExpect(status().isForbidden());
    }
}
