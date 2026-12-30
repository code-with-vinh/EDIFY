package com.edify.api.payment.presentation;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.edify.api.payment.application.PaymentService;
import com.edify.api.payment.presentation.dto.PaymentCreateRequest;
import com.edify.api.payment.presentation.dto.PaymentCreateResponse;
import com.edify.api.payment.presentation.dto.PaymentOrderResponse;
import com.edify.api.payment.presentation.dto.WebhookResponse;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
public class PaymentController {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public PaymentController(PaymentService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/payments/sepay/create")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentCreateResponse createSepayOrder(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody PaymentCreateRequest request) {
        return paymentService.createOrder(currentUser.id(), request.planId());
    }

    @PostMapping("/payments/sepay/webhook")
    public WebhookResponse sepayWebhook(
            @RequestBody String rawBody,
            @RequestHeader HttpHeaders headers) throws Exception {
        Map<String, Object> payload = objectMapper.readValue(rawBody, new TypeReference<>() {
        });
        boolean processed = paymentService.processSepayWebhook(
                payload,
                rawBody,
                headers.getFirst("X-SePay-Signature"),
                headers.getFirst("X-SePay-Timestamp"));
        return new WebhookResponse(true, processed);
    }

    @GetMapping("/payments/orders/{id}")
    public PaymentOrderResponse getOrder(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return paymentService.getLearnerOrder(currentUser.id(), id);
    }

    @GetMapping("/me/payments")
    public List<PaymentOrderResponse> learnerPayments(@AuthenticationPrincipal CurrentUser currentUser) {
        return paymentService.listLearnerOrders(currentUser.id());
    }
}
