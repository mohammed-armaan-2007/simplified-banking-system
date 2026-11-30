package com.bank.routing.client;

import com.bank.routing.dto.TransactionRequest;
import com.bank.routing.dto.TransactionResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.time.Instant;

@Component
public class HttpProcessingGatewayClient implements ProcessingGatewayClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public HttpProcessingGatewayClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.processing.base-url}") String processingBaseUrl,
            ObjectMapper objectMapper) {
        this.restClient = restClientBuilder.baseUrl(processingBaseUrl).build();
        this.objectMapper = objectMapper;
    }

    @Override
    public ResponseEntity<TransactionResponse> forwardToProcessor(TransactionRequest request) {
        try {
            return restClient.post()
                    .uri("/process")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .toEntity(TransactionResponse.class);
        } catch (HttpStatusCodeException ex) {
            TransactionResponse body = parseErrorBody(ex.getResponseBodyAsByteArray(), request);
            return ResponseEntity.status(ex.getStatusCode()).body(body);
        } catch (ResourceAccessException ex) {
            TransactionResponse unavailable = new TransactionResponse(
                    null,
                    "FAILED",
                    "Transaction processing system is currently unavailable.",
                    request.getType(),
                    request.getAmount(),
                    maskCard(request.getCardNumber()),
                    null,
                    Instant.now()
            );
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(unavailable);
        }
    }

    private TransactionResponse parseErrorBody(byte[] bodyBytes, TransactionRequest request) {
        if (bodyBytes != null && bodyBytes.length > 0) {
            try {
                return objectMapper.readValue(bodyBytes, TransactionResponse.class);
            } catch (IOException ignored) {
                // Fall back to generic structured error if processor returned non-standard body
            }
        }
        return new TransactionResponse(
                null,
                "FAILED",
                "Transaction declined by processing system.",
                request.getType(),
                request.getAmount(),
                maskCard(request.getCardNumber()),
                null,
                Instant.now()
        );
    }

    private String maskCard(String cardNumber) {
        if (cardNumber == null) {
            return "****";
        }
        String digits = cardNumber.replaceAll("[\\s-]+", "");
        if (digits.length() <= 8) {
            return "****";
        }
        return digits.substring(0, 4) + " **** **** " + digits.substring(digits.length() - 4);
    }
}

