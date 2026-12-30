package com.edify.api.payment.presentation.dto;

import java.util.Map;

public record PaymentCreateResponse(
        PaymentOrderResponse order,
        String checkoutUrl,
        Map<String, Object> embeddedCheckoutData
) {
}
