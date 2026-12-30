package com.edify.api.payment.domain;

import java.util.Map;

public record SepayCheckoutSession(
        String paymentLinkId,
        String checkoutUrl,
        String reference,
        Map<String, Object> qrData
) {
}
