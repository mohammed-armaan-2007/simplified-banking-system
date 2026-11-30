package com.bank.processing.controller;

import com.bank.processing.dto.AdminDashboardResponse;
import com.bank.processing.dto.TransactionItemResponse;
import com.bank.processing.service.AccountQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final AccountQueryService accountQueryService;

    public AdminController(AccountQueryService accountQueryService) {
        this.accountQueryService = accountQueryService;
    }

    @GetMapping("/transactions")
    public List<TransactionItemResponse> getAllTransactions() {
        return accountQueryService.getAllTransactionsForAdmin();
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse getDashboardSummary() {
        return accountQueryService.getAdminDashboard();
    }
}

