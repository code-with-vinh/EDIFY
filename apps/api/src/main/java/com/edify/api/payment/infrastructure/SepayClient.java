package com.edify.api.payment.infrastructure;

import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.domain.SepayCheckoutSession;

@Component
public class SepayClient {

    private final String bankCode;
    private final String accountNumber;

    public SepayClient(
            @Value("${app.sepay.bank-code:}") String bankCode,
            @Value("${app.sepay.account-number:}") String accountNumber) {
        this.bankCode = bankCode;
        this.accountNumber = accountNumber;
    }

    public SepayCheckoutSession createCheckout(PaymentOrder order) {
        String reference = order.getOrderCode();
        String checkoutUrl = createQrUrl(order, reference);
        if (bankCode == null || bankCode.isBlank() || accountNumber == null || accountNumber.isBlank()) {
            checkoutUrl = "http://localhost:3000/subscription/checkout?orderId=" + order.getId();
        }
        return new SepayCheckoutSession(reference, checkoutUrl, reference, Map.of(
                "provider", "SEPAY",
                "bankCode", text(bankCode),
                "accountNumber", maskAccount(accountNumber),
                "amount", order.getAmount().setScale(0, RoundingMode.HALF_UP),
                "description", reference,
                "qrUrl", checkoutUrl));
    }

    public boolean hasConfiguredAccount() {
        return accountNumber != null && !accountNumber.isBlank();
    }

    public boolean isExpectedAccount(String value) {
        return !hasConfiguredAccount() || text(accountNumber).equals(text(value).trim());
    }

    private String createQrUrl(PaymentOrder order, String reference) {
        String amount = order.getAmount().setScale(0, RoundingMode.HALF_UP).toPlainString();
        return "https://qr.sepay.vn/img?acc=%s&bank=%s&amount=%s&des=%s".formatted(
                encode(accountNumber),
                encode(bankCode),
                encode(amount),
                encode(reference));
    }

    private String encode(String value) {
        return URLEncoder.encode(text(value), StandardCharsets.UTF_8);
    }

    private String text(String value) {
        return value == null ? "" : value;
    }

    private String maskAccount(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.length() <= 4 ? "****" : "****" + value.substring(value.length() - 4);
    }
}
