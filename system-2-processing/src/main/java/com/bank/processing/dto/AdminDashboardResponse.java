package com.bank.processing.dto;

import java.math.BigDecimal;

public record AdminDashboardResponse(
        long totalTransactions,
        long successfulTransactions,
        long failedTransactions,
        BigDecimal totalTopupAmount,
        BigDecimal totalWithdrawAmount,
        BigDecimal totalTransactionVolume,
        BigDecimal totalAccountsBalance
) {
}

