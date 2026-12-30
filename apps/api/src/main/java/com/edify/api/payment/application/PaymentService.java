package com.edify.api.payment.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.exception.PaymentConflictException;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.domain.PaymentTransaction;
import com.edify.api.payment.domain.SepayCheckoutSession;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.payment.infrastructure.PaymentTransactionRepository;
import com.edify.api.payment.infrastructure.SepayClient;
import com.edify.api.payment.infrastructure.SepayWebhookVerifier;
import com.edify.api.payment.presentation.dto.PaymentCreateResponse;
import com.edify.api.payment.presentation.dto.PaymentOrderResponse;
import com.edify.api.subscription.application.SubscriptionService;
import com.edify.api.subscription.domain.SubscriptionPlan;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class PaymentService {

    private final PaymentOrderRepository orderRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final SubscriptionService subscriptionService;
    private final SepayClient sepayClient;
    private final SepayWebhookVerifier webhookVerifier;
    private final PaymentMapper mapper;
    private final boolean requireEmailVerification;
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final Pattern SEPAY_ORDER_CODE = Pattern.compile("\\bEDIFY[A-Z0-9]+\\b", Pattern.CASE_INSENSITIVE);

    public PaymentService(
            PaymentOrderRepository orderRepository,
            PaymentTransactionRepository transactionRepository,
            UserRepository userRepository,
            SubscriptionService subscriptionService,
            SepayClient sepayClient,
            SepayWebhookVerifier webhookVerifier,
            PaymentMapper mapper,
            @org.springframework.beans.factory.annotation.Value("${app.auth.require-email-verification:true}")
            boolean requireEmailVerification) {
        this.orderRepository = orderRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.subscriptionService = subscriptionService;
        this.sepayClient = sepayClient;
        this.webhookVerifier = webhookVerifier;
        this.mapper = mapper;
        this.requireEmailVerification = requireEmailVerification;
    }

    @Transactional
    public PaymentCreateResponse createOrder(UUID learnerId, Long planId) {
        User learner = userRepository.findById(learnerId)
                .orElseThrow(() -> new IllegalArgumentException("Learner was not found"));
        if (requireEmailVerification && !learner.isEmailVerified()) {
            throw new com.edify.api.exception.EmailNotVerifiedException(
                    "Please verify your email address before purchasing a subscription.");
        }
        SubscriptionPlan plan = subscriptionService.getActivePlan(planId);

        // Check for existing pending/checkout orders for the same learner + plan.
        // The DB partial unique index enforces this too, but we give a friendly message.
        orderRepository.findFirstByLearnerIdAndPlanIdAndStatusIn(
                learnerId, planId,
                List.of(com.edify.api.payment.domain.PaymentOrderStatus.PENDING,
                        com.edify.api.payment.domain.PaymentOrderStatus.CHECKOUT_OPENED))
                .ifPresent(existing -> {
                    throw new PaymentConflictException(
                            "You already have a pending payment order for this plan. Order code: " + existing.getOrderCode());
                });

        PaymentOrder order = new PaymentOrder(generateOrderCode(learnerId), learner, plan);
        try {
            orderRepository.save(order);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Order code collision, retrying with new code for learner {}", learnerId);
            order = new PaymentOrder(generateOrderCode(learnerId), learner, plan);
            orderRepository.save(order);
        }
        SepayCheckoutSession checkoutSession = sepayClient.createCheckout(order);
        order.attachCheckout(checkoutSession);
        PaymentOrder saved = orderRepository.save(order);
        return new PaymentCreateResponse(
                mapper.toResponse(saved),
                saved.getCheckoutUrl(),
                checkoutSession.qrData());
    }

    /**
     * Build a unique, collision-resistant order code that fits SePay's bank-narration
     * limits (alphanumeric, <= 25 chars in practice). Uses the learner UUID + a
     * compact timestamp + 4 random hex chars.
     */
    private String generateOrderCode(UUID learnerId) {
        String suffix = Long.toString(System.currentTimeMillis(), 36).toUpperCase(Locale.ROOT);
        String userPart = learnerId.toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        String randomPart = Integer.toHexString((int) (Math.random() * 0xFFFF)).toUpperCase(Locale.ROOT);
        return "EDIFY" + userPart + suffix + randomPart;
    }

    @Transactional(readOnly = true)
    public PaymentOrderResponse getLearnerOrder(UUID learnerId, Long orderId) {
        PaymentOrder order = orderRepository.findById(orderId)
                .filter(candidate -> candidate.getLearner().getId().equals(learnerId))
                .orElseThrow(() -> new IllegalArgumentException("Payment order was not found"));
        return mapper.toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<PaymentOrderResponse> listLearnerOrders(UUID learnerId) {
        return orderRepository.findByLearnerIdOrderByCreatedAtDesc(learnerId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public boolean processSepayWebhook(Map<String, Object> payload) {
        return processSepayWebhook(payload, "", "", "");
    }

    @Transactional
    public boolean processSepayWebhook(Map<String, Object> payload, String rawBody, String signature, String timestamp) {
        boolean signatureValid = webhookVerifier.verify(rawBody, signature, timestamp);
        List<String> orderCodeCandidates = resolveOrderCodeCandidates(payload);
        String orderCode = orderCodeCandidates.isEmpty() ? "" : orderCodeCandidates.getFirst();
        String providerEventId = text(payload.get("id"));
        String reference = text(payload.getOrDefault("referenceCode", providerEventId));
        String status = sepayStatus(payload);
        boolean accountMatched = sepayClient.isExpectedAccount(text(payload.get("accountNumber")));
        String idempotencyKey = "SEPAY:" + (providerEventId.isBlank() ? reference : providerEventId);

        log.info("[SePay webhook] id={} orderCode='{}' reference='{}' amount={} account={} accountMatched={} signatureValid={}",
                providerEventId, orderCode, reference,
                payload.get("transferAmount"), payload.get("accountNumber"),
                accountMatched, signatureValid);

        // 1. Reject if signature check fails
        if (!signatureValid) {
            log.warn("[SePay webhook] REJECTED — signature invalid. id={} orderCode='{}'", providerEventId, orderCode);
            PaymentOrder orderForLog = findOrderByCandidates(orderCodeCandidates).orElse(null);
            transactionRepository.save(new PaymentTransaction(orderForLog, providerEventId, reference, "WEBHOOK_SIG_INVALID", status, safeSummary(payload, rawBody, orderCode, status, reference, accountMatched), false, null, false));
            return false;
        }

        // 2. Reject if order not found
        PaymentOrder order = findOrderByCandidates(orderCodeCandidates).orElse(null);
        if (order == null) {
            log.warn("[SePay webhook] REJECTED — order not found for orderCode='{}'. id={}", orderCode, providerEventId);
            transactionRepository.save(new PaymentTransaction(null, providerEventId, reference, "WEBHOOK_ORDER_NOT_FOUND", status, safeSummary(payload, rawBody, orderCode, status, reference, accountMatched), true, null, false));
            return false;
        }
        orderCode = order.getOrderCode();

        // 3. Idempotency — deduplicate retries
        if (transactionRepository.existsByIdempotencyKey(idempotencyKey)) {
            log.info("[SePay webhook] DUPLICATE — already processed. idempotencyKey={}", idempotencyKey);
            transactionRepository.save(new PaymentTransaction(order, providerEventId + ":duplicate", reference, "WEBHOOK_DUPLICATE", status, safeSummary(payload, rawBody, orderCode, status, reference, accountMatched), true, null, false));
            return false;
        }

        // 4. Business validation (transferType=in, accountNumber, amount)
        if (!isEligibleIncomingTransfer(payload, order, accountMatched)) {
            log.warn("[SePay webhook] IGNORED — not eligible. transferType={} accountMatched={} amount={} expectedAmount={} id={}",
                    payload.get("transferType"), accountMatched, payload.get("transferAmount"), order.getAmount(), providerEventId);
            transactionRepository.save(new PaymentTransaction(order, providerEventId, reference, "WEBHOOK_IGNORED", status, safeSummary(payload, rawBody, orderCode, status, reference, accountMatched), true, idempotencyKey, false));
            return false;
        }

        // 5. Mark order SUCCESS and activate subscription
        Instant paidAt = Instant.now();
        order.markSuccess("Verified SePay webhook " + reference, paidAt);
        boolean changedSubscription = subscriptionService.activateFromVerifiedPayment(order.getLearner().getId(), order.getPlan(), order, paidAt);

        orderRepository.save(order);
        transactionRepository.save(new PaymentTransaction(order, providerEventId, reference, "WEBHOOK", status, safeSummary(payload, rawBody, orderCode, status, reference, accountMatched), true, idempotencyKey, changedSubscription));
        log.info("[SePay webhook] SUCCESS — orderCode='{}' changedSubscription={} id={}", orderCode, changedSubscription, providerEventId);
        return changedSubscription;
    }

    private boolean isEligibleIncomingTransfer(Map<String, Object> payload, PaymentOrder order, boolean accountMatched) {
        if (!"in".equalsIgnoreCase(text(payload.get("transferType")))) {
            return false;
        }
        return accountMatched && amount(payload.get("transferAmount")).compareTo(order.getAmount()) == 0;
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private BigDecimal amount(Object value) {
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.longValue());
        }
        try {
            return new BigDecimal(text(value));
        } catch (NumberFormatException exception) {
            throw new PaymentConflictException("Unsupported SePay transfer amount: " + value);
        }
    }

    private String sepayStatus(Map<String, Object> payload) {
        return "in".equalsIgnoreCase(text(payload.get("transferType"))) ? "PAID" : "IGNORED";
    }

    /**
     * Resolve the EDIFY order code from SePay webhook payload.
     *
     * Priority:
     *   1. Regex match on {@code content} — the bank narration set by the payer.
     *      SePay populates this from the QR description which contains the full
     *      order code (e.g. "EDIFY344990MPO1ZCF12FE").
     *   2. {@code code} field — SePay's own parsed code, but bank gateways often
     *      truncate it to ~15 chars, so this may be a partial match.
     *   3. {@code orderCode} field — legacy / direct API field.
     */
    private String resolveOrderCode(Map<String, Object> payload) {
        // 1. Try content first — always contains the full order code
        Matcher matcher = SEPAY_ORDER_CODE.matcher(text(payload.get("content")).toUpperCase());
        if (matcher.find()) {
            return matcher.group().toUpperCase();
        }
        // 2. Fall back to `code` or `orderCode` (may be truncated by gateway)
        String code = text(payload.getOrDefault("code", payload.get("orderCode"))).trim();
        return code.isBlank() ? "" : code.toUpperCase();
    }

    private List<String> resolveOrderCodeCandidates(Map<String, Object> payload) {
        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        addOrderCodeCandidate(candidates, payload.get("code"));
        addOrderCodeCandidate(candidates, payload.get("orderCode"));

        Matcher matcher = SEPAY_ORDER_CODE.matcher(text(payload.get("content")).toUpperCase());
        while (matcher.find()) {
            addOrderCodeCandidate(candidates, matcher.group());
        }
        return List.copyOf(candidates);
    }

    private void addOrderCodeCandidate(Set<String> candidates, Object value) {
        String candidate = text(value).trim().toUpperCase();
        if (!candidate.isBlank()) {
            candidates.add(candidate);
        }
    }

    private Optional<PaymentOrder> findOrderByCandidates(List<String> candidates) {
        for (String candidate : candidates) {
            Optional<PaymentOrder> order = orderRepository.findByOrderCode(candidate);
            if (order.isPresent()) {
                return order;
            }
        }
        return Optional.empty();
    }

    private Map<String, Object> safeSummary(Map<String, Object> payload, String rawBody, String orderCode, String status, String reference, boolean accountMatched) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("orderCode", orderCode);
        summary.put("status", status);
        summary.put("reference", reference);
        summary.put("sepayTransactionId", text(payload.get("id")));
        summary.put("gateway", text(payload.get("gateway")));
        summary.put("transferType", text(payload.get("transferType")));
        summary.put("transferAmount", text(payload.get("transferAmount")));
        summary.put("accountNumberMatched", accountMatched);
        summary.put("rawBody", text(rawBody));
        return summary;
    }
}
