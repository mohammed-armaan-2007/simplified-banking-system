package com.bank.processing.dto;

public record UserProfileResponse(
        String username,
        String fullName,
        String role,
        String maskedCardNumber
) {
}

