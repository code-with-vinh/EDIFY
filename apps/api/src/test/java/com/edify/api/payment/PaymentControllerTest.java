package com.edify.api.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PaymentControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private SubscriptionPlanRepository planRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider tokenProvider;

    @Test
    void learnerCanCreateOrderButCannotReadAnotherLearnersOrder() throws Exception {
        var plan = TestFixtures.plan(planRepository, "PAYMENT_PLAN_" + System.nanoTime(), 30, "99000");
        var learner = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "pay-a-" + System.nanoTime());
        var otherLearner = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "pay-b-" + System.nanoTime());
        String learnerToken = TestFixtures.token(tokenProvider, learner, RoleCode.STUDENT);
        String otherToken = TestFixtures.token(tokenProvider, otherLearner, RoleCode.STUDENT);

        String created = mockMvc.perform(post("/api/v1/payments/sepay/create")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + learnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planId\":%d}".formatted(plan.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.status").value("CHECKOUT_OPENED"))
                .andExpect(jsonPath("$.checkoutUrl").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long orderId = Long.valueOf(created.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(get("/api/v1/payments/orders/{id}", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + learnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId));

        mockMvc.perform(get("/api/v1/payments/orders/{id}", orderId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isBadRequest());
    }
}
