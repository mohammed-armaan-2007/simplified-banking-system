package com.bank.processing.controller;

import com.bank.processing.dto.ProcessTransactionRequest;
import com.bank.processing.dto.ProcessTransactionResponse;
import com.bank.processing.service.TransactionProcessingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransactionProcessingController {

    private final TransactionProcessingService processingService;

    public TransactionProcessingController(TransactionProcessingService processingService) {
        this.processingService = processingService;
    }

    @PostMapping("/process")
    public ResponseEntity<ProcessTransactionResponse> process(@Valid @RequestBody ProcessTransactionRequest request) {
        TransactionProcessingService.ProcessingOutcome outcome = processingService.process(request);
        return ResponseEntity.status(outcome.httpStatus()).body(outcome.body());
    }
}

