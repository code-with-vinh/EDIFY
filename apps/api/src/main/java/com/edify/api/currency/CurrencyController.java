package com.edify.api.currency;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.currency.dto.CurrencyTransactionResponse;
import com.edify.api.currency.dto.CurrencyWalletResponse;
import com.edify.api.security.CurrentUser;

@RestController
@RequestMapping("/api/v1/me/currency")
public class CurrencyController {

    private final CurrencyService currencyService;

    public CurrencyController(CurrencyService currencyService) {
        this.currencyService = currencyService;
    }

    @GetMapping
    public CurrencyWalletResponse wallet(@AuthenticationPrincipal CurrentUser currentUser) {
        return currencyService.wallet(currentUser.id());
    }

    @GetMapping("/transactions")
    public List<CurrencyTransactionResponse> transactions(@AuthenticationPrincipal CurrentUser currentUser) {
        return currencyService.transactions(currentUser.id());
    }
}
