package com.bank.processing.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionItemResponse(
        Long id,
        String transactionRef,
        String customerUsername,
        String maskedCardNumber,
        String type,
        BigDecimal amount,
        String status,
        String failureReason,
        BigDecimal balanceAfter,
        Instant createdAt
) {
}

