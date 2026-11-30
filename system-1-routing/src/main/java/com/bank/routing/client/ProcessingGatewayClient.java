package com.bank.routing.client;

import com.bank.routing.dto.TransactionRequest;
import com.bank.routing.dto.TransactionResponse;
import org.springframework.http.ResponseEntity;

public interface ProcessingGatewayClient {
    ResponseEntity<TransactionResponse> forwardToProcessor(TransactionRequest request);
}

