package com.bank.processing.dto;

import java.math.BigDecimal;

public record BalanceResponse(
        String username,
        String fullName,
        String maskedCardNumber,
        BigDecimal balance,
        String currency
) {
}

