package com.bank.routing.service;

import com.bank.routing.client.ProcessingGatewayClient;
import com.bank.routing.dto.TransactionRequest;
import com.bank.routing.dto.TransactionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;
import java.util.Set;

@Service
public class TransactionRoutingService {

    private static final Logger log = LoggerFactory.getLogger(TransactionRoutingService.class);
    private static final Set<String> SUPPORTED_TYPES = Set.of("withdraw", "topup");

    private final ProcessingGatewayClient processingGatewayClient;

    public TransactionRoutingService(ProcessingGatewayClient processingGatewayClient) {
        this.processingGatewayClient = processingGatewayClient;
    }

    public ResponseEntity<TransactionResponse> routeTransaction(TransactionRequest request) {
        String normalizedType = request.getType() == null ? "" : request.getType().trim().toLowerCase(Locale.ROOT);
        String normalizedCard = normalizeCardNumber(request.getCardNumber());
        String maskedCard = maskCard(normalizedCard);

        if (!SUPPORTED_TYPES.contains(normalizedType)) {
            log.info("Declined transaction for card {}: invalid type '{}'", maskedCard, normalizedType);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(failedResponse(
                            "Invalid transaction type. Allowed values are 'withdraw' or 'topup'.",
                            request.getType(),
                            request,
                            maskedCard
                    ));
        }

        if (!normalizedCard.matches("\\d{13,19}")) {
            log.info("Declined transaction: invalid card number format");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(failedResponse(
                            "Invalid card number format. Card number must contain 13 to 19 digits.",
                            normalizedType,
                            request,
                            maskedCard
                    ));
        }

        if (!normalizedCard.startsWith("4")) {
            log.info("Declined transaction for card {}: unsupported card range", maskedCard);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(failedResponse(
                            "Unsupported card range. Only cards starting with digit 4 are supported.",
                            normalizedType,
                            request,
                            maskedCard
                    ));
        }

        TransactionRequest forwardPayload = new TransactionRequest(
                normalizedCard,
                request.getPin(),
                request.getAmount(),
                normalizedType
        );

        log.info("Routing {} transaction for card {} to System 2", normalizedType, maskedCard);
        return processingGatewayClient.forwardToProcessor(forwardPayload);
    }

    private TransactionResponse failedResponse(
            String message,
            String type,
            TransactionRequest request,
            String maskedCard) {
        return new TransactionResponse(
                null,
                "FAILED",
                message,
                type,
                request.getAmount(),
                maskedCard,
                null,
                Instant.now()
        );
    }

    private String normalizeCardNumber(String rawCardNumber) {
        return rawCardNumber == null ? "" : rawCardNumber.replaceAll("[\\s-]+", "");
    }

    private String maskCard(String normalizedCard) {
        if (normalizedCard == null || normalizedCard.length() <= 8) {
            return "****";
        }
        return normalizedCard.substring(0, 4) + " **** **** " + normalizedCard.substring(normalizedCard.length() - 4);
    }
}

