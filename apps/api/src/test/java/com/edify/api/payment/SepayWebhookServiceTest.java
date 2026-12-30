package com.edify.api.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.payment.application.PaymentService;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.domain.PaymentTransaction;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.payment.infrastructure.PaymentTransactionRepository;
import com.edify.api.payment.infrastructure.SepayWebhookVerifier;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.subscription.infrastructure.UserSubscriptionRepository;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SepayWebhookServiceTest {

    @Autowired private PaymentService paymentService;
    @Autowired private PaymentOrderRepository orderRepository;
    @Autowired private PaymentTransactionRepository transactionRepository;
    @Autowired private UserSubscriptionRepository subscriptionRepository;
    @Autowired private SubscriptionPlanRepository planRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void verifiesSignatureAndProcessesSuccessfulWebhookIdempotently() {
        assertThat(new SepayWebhookVerifier("secret").verify("{}", "bad-signature", String.valueOf(java.time.Instant.now().getEpochSecond()))).isFalse();
        assertThat(new SepayWebhookVerifier("", true).verify("{}", "", "")).isFalse();

        var plan = TestFixtures.plan(planRepository, "WEBHOOK_PLAN_" + System.nanoTime(), 7, "49000");
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "webhook-" + System.nanoTime());
        var order = orderRepository.save(new PaymentOrder("ORDER-WEBHOOK-" + System.nanoTime(), user, plan));
        Map<String, Object> payload = Map.of(
                "id", 92704,
                "code", order.getOrderCode(),
                "transferType", "in",
                "transferAmount", 49000,
                "accountNumber", "0000000000",
                "referenceCode", "ref-1");
        String rawBody = """
                {"id":92704,"code":"%s","transferType":"in","transferAmount":49000,"accountNumber":"0000000000","referenceCode":"ref-1"}
                """.formatted(order.getOrderCode()).trim();
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String signature = "sha256=" + hmacSha256("secret", timestamp + "." + rawBody);

        assertThat(paymentService.processSepayWebhook(payload, rawBody, signature, timestamp)).isTrue();
        var subscription = subscriptionRepository.findByUserId(user.getId()).orElseThrow();
        var firstEnd = subscription.getCurrentPeriodEnd();

        assertThat(paymentService.processSepayWebhook(payload, rawBody, signature, timestamp)).isFalse();
        assertThat(subscriptionRepository.findByUserId(user.getId()).orElseThrow().getCurrentPeriodEnd()).isEqualTo(firstEnd);
        assertThat(transactionRepository.findAll()).extracting(PaymentTransaction::getEventType)
                .contains("WEBHOOK", "WEBHOOK_DUPLICATE");
        assertThat(transactionRepository.findAll())
                .anySatisfy(transaction -> assertThat(transaction.getRawSummary()).containsEntry("rawBody", rawBody));
    }

    @Test
    void processesWebhookWhenBankContentAppendsExtraCharactersAfterParsedCode() {
        var plan = TestFixtures.plan(planRepository, "WEBHOOK_SUFFIX_PLAN_" + System.nanoTime(), 30, "149000");
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "webhook-suffix-" + System.nanoTime());
        var order = orderRepository.save(new PaymentOrder("EDIFY344990MPO1", user, plan));
        Map<String, Object> payload = Map.ofEntries(
                Map.entry("gateway", "MBBank"),
                Map.entry("transactionDate", "2026-05-27 19:43:00"),
                Map.entry("accountNumber", "0000000000"),
                Map.entry("code", order.getOrderCode()),
                Map.entry("content", order.getOrderCode() + "ZCF12FE"),
                Map.entry("transferType", "in"),
                Map.entry("description", "BankAPINotify " + order.getOrderCode() + "ZCF12FE"),
                Map.entry("transferAmount", 149000),
                Map.entry("referenceCode", "FT26147819512971"),
                Map.entry("accumulated", 0),
                Map.entry("id", 60716211));
        String rawBody = """
                {"gateway":"MBBank","transactionDate":"2026-05-27 19:43:00","accountNumber":"0000000000","code":"%s","content":"%sZCF12FE","transferType":"in","description":"BankAPINotify %sZCF12FE","transferAmount":149000,"referenceCode":"FT26147819512971","accumulated":0,"id":60716211}
                """.formatted(order.getOrderCode(), order.getOrderCode(), order.getOrderCode()).trim();
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String signature = "sha256=" + hmacSha256("secret", timestamp + "." + rawBody);

        assertThat(paymentService.processSepayWebhook(payload, rawBody, signature, timestamp)).isTrue();

        assertThat(orderRepository.findByOrderCode(order.getOrderCode()).orElseThrow().getStatus().name()).isEqualTo("SUCCESS");
        assertThat(subscriptionRepository.findByUserId(user.getId()).orElseThrow().isActiveAt(Instant.now())).isTrue();
        assertThat(transactionRepository.findAll())
                .anySatisfy(transaction -> assertThat(transaction.getRawSummary()).containsEntry("orderCode", order.getOrderCode()));
    }

    private String hmacSha256(String secret, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte value : digest) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
