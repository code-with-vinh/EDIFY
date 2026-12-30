package com.edify.api.payment.presentation.dto;

public record WebhookResponse(
        boolean received,
        boolean processed
) {
}
