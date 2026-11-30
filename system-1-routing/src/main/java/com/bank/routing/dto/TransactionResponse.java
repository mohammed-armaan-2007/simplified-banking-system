package com.bank.routing.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        String transactionRef,
        String status,
        String message,
        String type,
        BigDecimal amount,
        String maskedCardNumber,
        BigDecimal balance,
        Instant timestamp
) {
}

