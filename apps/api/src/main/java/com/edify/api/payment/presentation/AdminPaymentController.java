package com.edify.api.payment.presentation;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.payment.application.AdminPaymentService;
import com.edify.api.payment.presentation.dto.AdminSubscriptionResponse;
import com.edify.api.payment.presentation.dto.PaymentOrderResponse;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminPaymentController {

    private final AdminPaymentService adminPaymentService;

    public AdminPaymentController(AdminPaymentService adminPaymentService) {
        this.adminPaymentService = adminPaymentService;
    }

    @GetMapping("/payments/orders")
    public List<PaymentOrderResponse> listPaymentOrders() {
        return adminPaymentService.listOrders();
    }

    @GetMapping("/subscriptions")
    public List<AdminSubscriptionResponse> listSubscriptions() {
        return adminPaymentService.listSubscriptions();
    }
}
