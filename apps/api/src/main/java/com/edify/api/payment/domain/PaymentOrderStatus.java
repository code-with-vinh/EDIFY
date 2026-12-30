package com.edify.api.payment.domain;

public enum PaymentOrderStatus {
    PENDING,
    CHECKOUT_OPENED,
    CANCELLED,
    FAILED,
    SUCCESS,
    EXPIRED
}
