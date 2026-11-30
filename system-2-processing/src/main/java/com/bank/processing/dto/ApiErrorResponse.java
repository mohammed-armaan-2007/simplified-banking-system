package com.bank.processing.dto;

import java.time.Instant;

public record ApiErrorResponse(
        String status,
        String message,
        Instant timestamp
) {
}

