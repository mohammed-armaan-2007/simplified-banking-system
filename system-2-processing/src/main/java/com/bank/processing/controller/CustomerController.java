package com.bank.processing.controller;

import com.bank.processing.dto.BalanceResponse;
import com.bank.processing.dto.TransactionItemResponse;
import com.bank.processing.service.AccountQueryService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CustomerController {

    private final AccountQueryService accountQueryService;

    public CustomerController(AccountQueryService accountQueryService) {
        this.accountQueryService = accountQueryService;
    }

    @GetMapping("/balance")
    public BalanceResponse getBalance(Authentication authentication) {
        return accountQueryService.getCustomerBalance(authentication.getName());
    }

    @GetMapping("/transactions")
    public List<TransactionItemResponse> getCustomerTransactions(Authentication authentication) {
        return accountQueryService.getCustomerTransactions(authentication.getName());
    }
}

