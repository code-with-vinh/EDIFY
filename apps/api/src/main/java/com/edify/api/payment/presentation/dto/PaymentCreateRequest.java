package com.edify.api.payment.presentation.dto;

import jakarta.validation.constraints.NotNull;

public record PaymentCreateRequest(
        @NotNull Long planId
) {
}
