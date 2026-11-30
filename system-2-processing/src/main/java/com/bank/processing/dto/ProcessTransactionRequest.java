package com.bank.processing.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class ProcessTransactionRequest {

    @JsonProperty("card_number")
    @NotBlank(message = "card_number is required")
    private String cardNumber;

    @NotBlank(message = "pin is required")
    private String pin;

    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.01", message = "amount must be greater than zero")
    private BigDecimal amount;

    @NotBlank(message = "type is required")
    private String type;

    public ProcessTransactionRequest() {
    }

    public ProcessTransactionRequest(String cardNumber, String pin, BigDecimal amount, String type) {
        this.cardNumber = cardNumber;
        this.pin = pin;
        this.amount = amount;
        this.type = type;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
    }

    public String getPin() {
        return pin;
    }

    public void setPin(String pin) {
        this.pin = pin;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        String maskedCard = (cardNumber != null && cardNumber.length() >= 4)
                ? "****" + cardNumber.substring(cardNumber.length() - 4)
                : "****";
        return "ProcessTransactionRequest{cardNumber='" + maskedCard + "', pin='[REDACTED]', amount=" + amount + ", type='" + type + "'}";
    }
}

